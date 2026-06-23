package com.corelite.fraud.listener;

import com.corelite.fraud.service.FraudEvaluationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class TransactionCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionCreatedListener.class);

    private final FraudEvaluationService fraudEvaluationService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public TransactionCreatedListener(FraudEvaluationService fraudEvaluationService,
                                      KafkaTemplate<String, String> kafkaTemplate,
                                      ObjectMapper objectMapper) {
        this.fraudEvaluationService = fraudEvaluationService;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trx.created", groupId = "fraud-service")
    public void handleTransactionCreated(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            String transactionId = (String) event.get("transactionId");

            log.info("Evaluating fraud for transaction: {}", transactionId);

            FraudEvaluationService.FraudDecision decision = fraudEvaluationService.evaluate(event);

            Map<String, Object> result = Map.of(
                    "transactionId", transactionId,
                    "decision", decision.getDecision(),
                    "fraudScore", decision.getScore(),
                    "ruleName", decision.getRuleName() != null ? decision.getRuleName() : "",
                    "reason", decision.getReason() != null ? decision.getReason() : ""
            );

            kafkaTemplate.send("trx.evaluated", objectMapper.writeValueAsString(result));
            log.info("Fraud evaluation complete for transaction {}: {}", transactionId, decision.getDecision());
        } catch (Exception e) {
            log.error("Error processing transaction event: {}", e.getMessage());
        }
    }
}
