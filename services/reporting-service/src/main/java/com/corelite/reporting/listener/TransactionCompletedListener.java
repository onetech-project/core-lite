package com.corelite.reporting.listener;

import com.corelite.reporting.model.TransactionDocument;
import com.corelite.reporting.service.ReportingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
public class TransactionCompletedListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionCompletedListener.class);

    private final ReportingService reportingService;
    private final ObjectMapper objectMapper;

    public TransactionCompletedListener(ReportingService reportingService, ObjectMapper objectMapper) {
        this.reportingService = reportingService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trx.completed", groupId = "reporting-service")
    public void handleTransactionCompleted(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);

            TransactionDocument doc = new TransactionDocument();
            doc.setTransactionId((String) event.get("transactionId"));
            doc.setAccountId((String) event.get("accountId"));
            doc.setAmount(new BigDecimal(event.get("amount").toString()));
            doc.setType((String) event.get("type"));
            doc.setStatus("COMPLETED");
            doc.setMerchantName((String) event.get("merchantName"));
            doc.setCategory((String) event.get("category"));
            doc.setCreatedAt(OffsetDateTime.parse((String) event.get("createdAt")));
            doc.setFraudScore(event.get("fraudScore") != null ? ((Number) event.get("fraudScore")).doubleValue() : null);

            reportingService.indexTransaction(doc);
            log.info("Indexed transaction {} to Elasticsearch", doc.getTransactionId());
        } catch (Exception e) {
            log.error("Error indexing transaction: {}", e.getMessage());
        }
    }
}
