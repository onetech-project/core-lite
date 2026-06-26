package com.corelite.notification.controller;

import com.corelite.notification.model.Notification;
import com.corelite.notification.repository.NotificationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAll() {
        List<Notification> notifications = notificationRepository.findAllByOrderByCreatedAtDesc();
        List<Map<String, Object>> body = notifications.stream()
                .map(n -> Map.<String, Object>of(
                        "id", n.getId(),
                        "accountId", n.getAccountId(),
                        "transactionId", n.getTransactionId() != null ? n.getTransactionId() : "",
                        "type", n.getType(),
                        "message", n.getMessage(),
                        "status", n.getStatus(),
                        "createdAt", n.getCreatedAt().toString()
                ))
                .toList();
        return ResponseEntity.ok(body);
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<Map<String, Object>>> getByAccount(@PathVariable UUID accountId) {
        List<Notification> notifications = notificationRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        List<Map<String, Object>> body = notifications.stream()
                .map(n -> Map.<String, Object>of(
                        "id", n.getId(),
                        "accountId", n.getAccountId(),
                        "transactionId", n.getTransactionId() != null ? n.getTransactionId() : "",
                        "type", n.getType(),
                        "message", n.getMessage(),
                        "status", n.getStatus(),
                        "createdAt", n.getCreatedAt().toString()
                ))
                .toList();
        return ResponseEntity.ok(body);
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(@PathVariable UUID id) {
        Notification notification = notificationRepository.findById(id).orElse(null);
        if (notification == null) return ResponseEntity.notFound().build();
        notification.setStatus("READ");
        notificationRepository.save(notification);
        return ResponseEntity.ok(Map.of("status", "read"));
    }
}
