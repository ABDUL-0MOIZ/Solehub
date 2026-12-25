package com.SoleHub.Inventory_Service.repository;

import com.SoleHub.Inventory_Service.model.InventoryOutboxEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryOutboxRepository extends JpaRepository<InventoryOutboxEvent, UUID> {
    List<InventoryOutboxEvent> findTop100ByPublishedAtIsNullOrderByOccurredAtAsc();
}
