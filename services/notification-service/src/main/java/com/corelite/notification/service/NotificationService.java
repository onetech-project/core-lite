package com.corelite.notification.service;

import com.corelite.notification.model.Notification;
import com.corelite.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final StringRedisTemplate redisTemplate;

    public NotificationService(NotificationRepository notificationRepository, StringRedisTemplate redisTemplate) {
        this.notificationRepository = notificationRepository;
        this.redisTemplate = redisTemplate;
    }

    public void sendTransactionNotification(String accountId, String transactionId, String type, String message) {
        String dedupKey = "notif:sent:" + accountId + ":" + transactionId;

        if (Boolean.TRUE.equals(redisTemplate.hasKey(dedupKey))) {
            log.debug("Notification already sent for transaction {}", transactionId);
            return;
        }

        log.info("Sending {} notification for account {}: {}", type, accountId, message);

        Notification notification = new Notification();
        notification.setAccountId(UUID.fromString(accountId));
        if (transactionId != null && !transactionId.isEmpty()) {
            notification.setTransactionId(UUID.fromString(transactionId));
        }
        notification.setType(type);
        notification.setMessage(message);
        notification.setStatus("UNREAD");
        notification.setCreatedAt(OffsetDateTime.now());
        notificationRepository.save(notification);

        redisTemplate.opsForValue().set(dedupKey, "1", 5, TimeUnit.MINUTES);
    }
}
