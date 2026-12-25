package com.SoleHub.Inventory_Service.service;

import com.SoleHub.Inventory_Service.model.InventoryOutboxEvent;
import com.SoleHub.Inventory_Service.repository.InventoryOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
public class InventoryOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(InventoryOutboxPublisher.class);
    private final InventoryOutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    public InventoryOutboxPublisher(InventoryOutboxRepository outboxRepository,
                                   KafkaTemplate<String, String> kafkaTemplate,
                                   @Value("${solehub.inventory.kafka-topic:inventory.events}") String topic) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${solehub.inventory.outbox-poll-ms:1000}")
    @Transactional
    public void publishPending() {
        for (InventoryOutboxEvent event : outboxRepository.findTop100ByPublishedAtIsNullOrderByOccurredAtAsc()) {
            try {
                kafkaTemplate.send(topic, event.getAggregateId().toString(), event.getPayload()).get(5, TimeUnit.SECONDS);
                event.setPublishedAt(Instant.now());
            } catch (Exception e) {
                log.warn("Kafka publish failed for inventory event {}; it will be retried", event.getId(), e);
                break;
            }
        }
    }
}
