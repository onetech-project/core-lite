package com.corelite.transaction.service;

import com.corelite.transaction.model.EventOutbox;
import com.corelite.transaction.model.Transaction;
import com.corelite.transaction.repository.EventOutboxRepository;
import com.corelite.transaction.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final EventOutboxRepository outboxRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${account-service.url:http://account-service:8081}")
    private String accountServiceUrl;

    public TransactionService(TransactionRepository transactionRepository,
                              EventOutboxRepository outboxRepository,
                              StringRedisTemplate redisTemplate,
                              ObjectMapper objectMapper,
                              RestTemplate restTemplate) {
        this.transactionRepository = transactionRepository;
        this.outboxRepository = outboxRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
    }

    @Transactional
    public Transaction initiateTransfer(UUID accountId, UUID counterpartyAccountId, BigDecimal amount,
                                         String receiverName, String category, String description, String clientRef) {
        // Idempotency check
        String idempotencyKey = "idempotency:" + clientRef;
        String existingTrxId = redisTemplate.opsForValue().get(idempotencyKey);
        if (existingTrxId != null) {
            throw new RuntimeException("Duplicate request: transaction already processed");
        }

        // Lock amount on source account
        lockAmount(accountId, amount);

        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setAccountId(accountId);
        transaction.setCounterpartyAccountId(counterpartyAccountId);
        transaction.setRefNumber(clientRef);
        transaction.setType("DEBIT");
        transaction.setAmount(amount);
        transaction.setStatus("PENDING");
        transaction.setReceiverName(receiverName);
        transaction.setCategory(category);
        transaction.setDescription(description);
        transaction.setCreatedAt(OffsetDateTime.now());

        transaction = transactionRepository.save(transaction);

        // Create outbox event (atomic with transaction)
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "transactionId", transaction.getId().toString(),
                    "accountId", accountId.toString(),
                    "counterpartyAccountId", counterpartyAccountId.toString(),
                    "amount", amount.toString(),
                    "type", transaction.getType(),
                    "receiverName", receiverName != null ? receiverName : "",
                    "category", category != null ? category : "",
                    "createdAt", transaction.getCreatedAt().toString()
            ));

            EventOutbox outboxEvent = new EventOutbox();
            outboxEvent.setTopic("trx.created");
            outboxEvent.setPayload(payload);
            outboxEvent.setPublished(false);
            outboxRepository.save(outboxEvent);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create outbox event", e);
        }

        // Set idempotency key (24h TTL)
        redisTemplate.opsForValue().set(idempotencyKey, transaction.getId().toString(), 24, TimeUnit.HOURS);

        return transaction;
    }

    @Transactional
    public void completeTransaction(UUID transactionId, double fraudScore) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        // Complete the transfer: credit destination, release lock on source
        completeTransfer(transaction.getAccountId(), transaction.getCounterpartyAccountId(), transaction.getAmount());

        transaction.setStatus("COMPLETED");
        transaction.setFraudScore(fraudScore);
        transactionRepository.save(transaction);

        // Publish trx.completed for notification-service and reporting-service
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "transactionId", transactionId.toString(),
                    "accountId", transaction.getAccountId().toString(),
                    "counterpartyAccountId", transaction.getCounterpartyAccountId() != null ? transaction.getCounterpartyAccountId().toString() : "",
                    "amount", transaction.getAmount().toString(),
                    "type", transaction.getType(),
                    "status", "COMPLETED",
                    "receiverName", transaction.getReceiverName() != null ? transaction.getReceiverName() : "",
                    "category", transaction.getCategory() != null ? transaction.getCategory() : "",
                    "createdAt", transaction.getCreatedAt().toString(),
                    "fraudScore", transaction.getFraudScore() != null ? transaction.getFraudScore() : 0.0
            ));
            EventOutbox outboxEvent = new EventOutbox();
            outboxEvent.setTopic("trx.completed");
            outboxEvent.setPayload(payload);
            outboxEvent.setPublished(false);
            outboxRepository.save(outboxEvent);
        } catch (Exception e) {
            log.error("Failed to publish trx.completed event: {}", e.getMessage());
        }
    }

    @Transactional
    public void flagTransaction(UUID transactionId, double fraudScore, String reason) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        // Refund: release lock on source account
        refundAmount(transaction.getAccountId(), transaction.getAmount());

        transaction.setStatus("FLAGGED");
        transaction.setFraudScore(fraudScore);
        transactionRepository.save(transaction);

        // Publish fraud alert
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "transactionId", transactionId.toString(),
                    "accountId", transaction.getAccountId().toString(),
                    "reason", reason,
                    "fraudScore", fraudScore
            ));

            EventOutbox alertEvent = new EventOutbox();
            alertEvent.setTopic("fraud.alerts");
            alertEvent.setPayload(payload);
            alertEvent.setPublished(false);
            outboxRepository.save(alertEvent);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create fraud alert event", e);
        }
    }

    @Transactional(readOnly = true)
    public Transaction getTransaction(UUID transactionId) {
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
    }

    @Transactional(readOnly = true)
    public java.util.List<Transaction> getTransactionsByAccount(UUID accountId) {
        return transactionRepository.findByAccountIdOrCounterpartyAccountIdOrderByCreatedAtDesc(accountId);
    }

    private void lockAmount(UUID accountId, BigDecimal amount) {
        try {
            String url = accountServiceUrl + "/accounts/lock";
            log.info("Locking amount {} on account {} via {}", amount, accountId, url);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(Map.of(
                    "accountId", accountId.toString(),
                    "amount", amount.toString()
            ));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, request, String.class);
            log.info("Lock response: {}", response.getStatusCode());
        } catch (Exception e) {
            log.error("Failed to lock amount on account {}: {}", accountId, e.getMessage(), e);
            throw new RuntimeException("Failed to lock amount on source account", e);
        }
    }

    private void completeTransfer(UUID sourceAccountId, UUID destinationAccountId, BigDecimal amount) {
        try {
            String url = accountServiceUrl + "/accounts/complete-transfer";
            log.info("Completing transfer from {} to {} amount {} via {}", sourceAccountId, destinationAccountId, amount, url);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(Map.of(
                    "sourceAccountId", sourceAccountId.toString(),
                    "destinationAccountId", destinationAccountId.toString(),
                    "amount", amount.toString()
            ));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, request, String.class);
            log.info("Complete transfer response: {}", response.getStatusCode());
        } catch (Exception e) {
            log.error("Failed to complete transfer from {} to {}: {}", sourceAccountId, destinationAccountId, e.getMessage(), e);
            throw new RuntimeException("Failed to complete transfer", e);
        }
    }

    private void refundAmount(UUID accountId, BigDecimal amount) {
        try {
            String url = accountServiceUrl + "/accounts/refund";
            log.info("Refunding amount {} to account {} via {}", amount, accountId, url);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(Map.of(
                    "accountId", accountId.toString(),
                    "amount", amount.toString()
            ));
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, request, String.class);
            log.info("Refund response: {}", response.getStatusCode());
        } catch (Exception e) {
            log.error("Failed to refund amount to account {}: {}", accountId, e.getMessage(), e);
            throw new RuntimeException("Failed to refund amount to source account", e);
        }
    }
}