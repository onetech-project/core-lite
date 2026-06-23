package com.corelite.transaction.repository;

import com.corelite.transaction.model.EventOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface EventOutboxRepository extends JpaRepository<EventOutbox, UUID> {
    List<EventOutbox> findByPublishedFalseOrderByCreatedAtAsc();

    @Modifying
    @Query("UPDATE EventOutbox e SET e.published = true WHERE e.id = :id")
    void markAsPublished(UUID id);
}