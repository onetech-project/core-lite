package com.corelite.notification.listener;

import com.corelite.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class TransactionCompletedListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionCompletedListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public TransactionCompletedListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trx.completed", groupId = "notification-service")
    public void handleTransactionCompleted(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            String accountId = (String) event.get("accountId");
            String transactionId = (String) event.get("transactionId");
            String type = (String) event.get("type");
            String amount = event.get("amount").toString();

            String notifMessage = "Transaction " + type + " of " + amount + " completed successfully";
            notificationService.sendTransactionNotification(accountId, transactionId, "TRANSACTION", notifMessage);
        } catch (Exception e) {
            log.error("Error sending transaction notification: {}", e.getMessage());
        }
    }
}
