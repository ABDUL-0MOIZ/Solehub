package com.SoleHub.Inventory_Service.repository;

import com.SoleHub.Inventory_Service.model.InventoryMovement;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, UUID> {
    List<InventoryMovement> findTop100ByVariantIdOrderByOccurredAtDesc(UUID variantId);
}
