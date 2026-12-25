package com.SoleHub.Inventory_Service.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_movements", indexes = {
        @Index(name = "idx_movement_variant_time", columnList = "variant_id, occurred_at"),
        @Index(name = "idx_movement_reference", columnList = "reference_id")})
public class InventoryMovement {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "product_id", nullable = false)
    private UUID productId;
    @Column(name = "variant_id", nullable = false)
    private UUID variantId;
    @Column(name = "warehouse_code", nullable = false, length = 40)
    private String warehouseCode;
    @Column(name = "movement_type", nullable = false, length = 30)
    private String movementType;
    @Column(name = "quantity_delta", nullable = false)
    private int quantityDelta;
    @Column(name = "quantity_reserved_delta", nullable = false)
    private int quantityReservedDelta;
    @Column(name = "quantity_on_hand_after", nullable = false)
    private int quantityOnHandAfter;
    @Column(name = "quantity_reserved_after", nullable = false)
    private int quantityReservedAfter;
    @Column(name = "reference_id", length = 100)
    private String referenceId;
    @Column(length = 250)
    private String reason;
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @PrePersist void onCreate() { occurredAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public UUID getVariantId() { return variantId; }
    public void setVariantId(UUID variantId) { this.variantId = variantId; }
    public String getWarehouseCode() { return warehouseCode; }
    public void setWarehouseCode(String warehouseCode) { this.warehouseCode = warehouseCode; }
    public String getMovementType() { return movementType; }
    public void setMovementType(String movementType) { this.movementType = movementType; }
    public int getQuantityDelta() { return quantityDelta; }
    public void setQuantityDelta(int quantityDelta) { this.quantityDelta = quantityDelta; }
    public int getQuantityReservedDelta() { return quantityReservedDelta; }
    public void setQuantityReservedDelta(int value) { this.quantityReservedDelta = value; }
    public int getQuantityOnHandAfter() { return quantityOnHandAfter; }
    public void setQuantityOnHandAfter(int value) { this.quantityOnHandAfter = value; }
    public int getQuantityReservedAfter() { return quantityReservedAfter; }
    public void setQuantityReservedAfter(int value) { this.quantityReservedAfter = value; }
    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Instant getOccurredAt() { return occurredAt; }
}
