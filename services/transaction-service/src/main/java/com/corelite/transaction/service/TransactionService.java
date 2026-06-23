package com.corelite.transaction.service;

import com.corelite.transaction.model.EventOutbox;
import com.corelite.transaction.model.Transaction;
import com.corelite.transaction.repository.EventOutboxRepository;
import com.corelite.transaction.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final EventOutboxRepository outboxRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public TransactionService(TransactionRepository transactionRepository,
                              EventOutboxRepository outboxRepository,
                              StringRedisTemplate redisTemplate,
                              ObjectMapper objectMapper) {
        this.transactionRepository = transactionRepository;
        this.outboxRepository = outboxRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Transaction initiateTransfer(UUID accountId, UUID counterpartyAccountId, BigDecimal amount,
                                         String merchantName, String category, String description, String clientRef) {
        // Idempotency check
        String idempotencyKey = "idempotency:" + clientRef;
        String existingTrxId = redisTemplate.opsForValue().get(idempotencyKey);
        if (existingTrxId != null) {
            throw new RuntimeException("Duplicate request: transaction already processed");
        }

        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setAccountId(accountId);
        transaction.setCounterpartyAccountId(counterpartyAccountId);
        transaction.setRefNumber(clientRef);
        transaction.setType("DEBIT");
        transaction.setAmount(amount);
        transaction.setStatus("PENDING");
        transaction.setMerchantName(merchantName);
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
                    "merchantName", merchantName != null ? merchantName : "",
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

        transaction.setStatus("COMPLETED");
        transaction.setFraudScore(fraudScore);
        transactionRepository.save(transaction);
    }

    @Transactional
    public void flagTransaction(UUID transactionId, double fraudScore, String reason) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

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
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }
}