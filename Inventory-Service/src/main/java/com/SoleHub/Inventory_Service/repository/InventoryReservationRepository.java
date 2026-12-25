package com.SoleHub.Inventory_Service.repository;

import com.SoleHub.Inventory_Service.model.InventoryReservation;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, UUID> {
    Optional<InventoryReservation> findByReferenceIdAndVariantIdAndWarehouseCode(String referenceId, UUID variantId, String warehouseCode);
    List<InventoryReservation> findTop100ByStatusAndExpiresAtBeforeOrderByExpiresAtAsc(com.SoleHub.Inventory_Service.model.ReservationStatus status, Instant cutoff);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from InventoryReservation r where r.id = :id")
    Optional<InventoryReservation> findLockedById(@Param("id") UUID id);
}
