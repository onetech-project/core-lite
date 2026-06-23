package com.corelite.notification.listener;

import com.corelite.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class FraudAlertListener {

    private static final Logger log = LoggerFactory.getLogger(FraudAlertListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public FraudAlertListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "fraud.alerts", groupId = "notification-service")
    public void handleFraudAlert(String message) {
        try {
            Map<String, Object> event = objectMapper.readValue(message, Map.class);
            String accountId = (String) event.get("accountId");
            String transactionId = (String) event.get("transactionId");
            String reason = (String) event.get("reason");

            String notifMessage = "FRAUD ALERT: Transaction " + transactionId + " flagged - " + reason;
            notificationService.sendTransactionNotification(accountId, transactionId, "FRAUD_ALERT", notifMessage);
        } catch (Exception e) {
            log.error("Error sending fraud notification: {}", e.getMessage());
        }
    }
}
