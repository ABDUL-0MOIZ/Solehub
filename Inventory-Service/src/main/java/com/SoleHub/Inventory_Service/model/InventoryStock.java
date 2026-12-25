package com.SoleHub.Inventory_Service.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_stock", uniqueConstraints = @UniqueConstraint(
        name = "uq_inventory_variant_warehouse", columnNames = {"variant_id", "warehouse_code"}),
        indexes = {@Index(name = "idx_inventory_product", columnList = "product_id"),
                @Index(name = "idx_inventory_sku", columnList = "sku")})
public class InventoryStock {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "product_id", nullable = false)
    private UUID productId;
    @Column(name = "variant_id", nullable = false)
    private UUID variantId;
    @Column(nullable = false, length = 80)
    private String sku;
    @Column(name = "warehouse_code", nullable = false, length = 40)
    private String warehouseCode;
    @Column(name = "quantity_on_hand", nullable = false)
    private int quantityOnHand;
    @Column(name = "quantity_reserved", nullable = false)
    private int quantityReserved;
    @Version
    private long version;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public UUID getVariantId() { return variantId; }
    public void setVariantId(UUID variantId) { this.variantId = variantId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getWarehouseCode() { return warehouseCode; }
    public void setWarehouseCode(String warehouseCode) { this.warehouseCode = warehouseCode; }
    public int getQuantityOnHand() { return quantityOnHand; }
    public void setQuantityOnHand(int quantityOnHand) { this.quantityOnHand = quantityOnHand; }
    public int getQuantityReserved() { return quantityReserved; }
    public void setQuantityReserved(int quantityReserved) { this.quantityReserved = quantityReserved; }
    public long getVersion() { return version; }
    public Instant getUpdatedAt() { return updatedAt; }
}
