package com.corelite.transaction.listener;

import com.corelite.transaction.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.UUID;

@Service
public class FraudEvaluatedListener {

    private static final Logger log = LoggerFactory.getLogger(FraudEvaluatedListener.class);

    private final TransactionService transactionService;
    private final ObjectMapper objectMapper;

    public FraudEvaluatedListener(TransactionService transactionService, ObjectMapper objectMapper) {
        this.transactionService = transactionService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trx.evaluated", groupId = "transaction-service")
    public void handleFraudEvaluated(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            String transactionId = (String) event.get("transactionId");
            String decision = (String) event.get("decision");
            double fraudScore = ((Number) event.get("fraudScore")).doubleValue();
            String reason = (String) event.get("reason");

            UUID txnId = UUID.fromString(transactionId);

            if ("FLAGGED".equals(decision)) {
                transactionService.flagTransaction(txnId, fraudScore, reason);
                log.info("Transaction {} flagged: {}", transactionId, reason);
            } else {
                transactionService.completeTransaction(txnId, fraudScore);
                log.info("Transaction {} completed with fraud score: {}", transactionId, fraudScore);
            }
        } catch (Exception e) {
            log.error("Error processing fraud evaluation: {}", e.getMessage());
        }
    }
}
