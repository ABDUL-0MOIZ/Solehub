package com.SoleHub.Inventory_Service.repository;

import com.SoleHub.Inventory_Service.model.InventoryStock;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryStockRepository extends JpaRepository<InventoryStock, UUID> {
    Optional<InventoryStock> findByVariantIdAndWarehouseCode(UUID variantId, String warehouseCode);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from InventoryStock s where s.variantId = :variantId and s.warehouseCode = :warehouseCode")
    Optional<InventoryStock> findLocked(@Param("variantId") UUID variantId, @Param("warehouseCode") String warehouseCode);
    List<InventoryStock> findByProductId(UUID productId);
}
