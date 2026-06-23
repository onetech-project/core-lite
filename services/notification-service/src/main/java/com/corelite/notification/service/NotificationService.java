package com.corelite.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.util.concurrent.TimeUnit;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final StringRedisTemplate redisTemplate;

    public NotificationService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void sendTransactionNotification(String accountId, String transactionId, String type, String message) {
        String dedupKey = "notif:sent:" + accountId + ":" + transactionId;

        if (Boolean.TRUE.equals(redisTemplate.hasKey(dedupKey))) {
            log.debug("Notification already sent for transaction {}", transactionId);
            return;
        }

        log.info("Sending {} notification for account {}: {}", type, accountId, message);
        System.out.println("NOTIFICATION: [" + type + "] Account " + accountId + " - " + message);

        redisTemplate.opsForValue().set(dedupKey, "1", 5, TimeUnit.MINUTES);
    }
}
