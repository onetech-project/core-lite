package com.corelite.notification.repository;

import com.corelite.notification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByAccountIdOrderByCreatedAtDesc(UUID accountId);
    List<Notification> findByAccountIdAndStatusOrderByCreatedAtDesc(UUID accountId, String status);
    List<Notification> findAllByOrderByCreatedAtDesc();
}
