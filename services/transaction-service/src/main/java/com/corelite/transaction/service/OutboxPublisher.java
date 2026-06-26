package com.corelite.transaction.service;

import com.corelite.transaction.model.EventOutbox;
import com.corelite.transaction.repository.EventOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final EventOutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisher(EventOutboxRepository outboxRepository, KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void publishPendingEvents() {
        List<EventOutbox> pendingEvents = outboxRepository.findByPublishedFalseOrderByCreatedAtAsc();

        for (EventOutbox event : pendingEvents) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getPayload()).get();
                outboxRepository.markAsPublished(event.getId());
                log.info("Published event {} to topic {}", event.getId(), event.getTopic());
            } catch (Exception e) {
                log.error("Failed to publish event {}: {}", event.getId(), e.getMessage());
            }
        }

        if (pendingEvents.isEmpty()) {
            log.debug("No pending outbox events");
        } else {
            log.info("Processed {} pending outbox events", pendingEvents.size());
        }
    }
}