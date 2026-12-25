package com.SoleHub.Order_Service.event;

import com.SoleHub.Order_Service.service.OrderPersistenceService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Marks an order when Inventory publishes that its temporary stock hold expired. */
@Component
public class InventoryEventListener {
    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);
    private final ObjectMapper objectMapper;
    private final OrderPersistenceService persistence;

    public InventoryEventListener(ObjectMapper objectMapper, OrderPersistenceService persistence) {
        this.objectMapper = objectMapper;
        this.persistence = persistence;
    }

    @KafkaListener(topics = "${solehub.order.inventory-topic:inventory.events}",
            groupId = "${spring.kafka.consumer.group-id:solehub-order-service}")
    public void onInventoryEvent(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            if (!"inventory.stock.released".equals(event.path("eventType").asText())
                    || !"Reservation expired".equals(event.path("reason").asText())) return;

            String reference = event.path("referenceId").asText();
            int separator = reference.indexOf(':');
            if (separator < 1) return;
            UUID orderId = UUID.fromString(reference.substring(0, separator));
            persistence.markReservationExpired(orderId);
        } catch (Exception exception) {
            // Throwing lets Kafka retry the event instead of silently losing a state update.
            log.error("Could not apply inventory expiry event", exception);
            throw new IllegalStateException("Inventory event could not be processed", exception);
        }
    }
}
