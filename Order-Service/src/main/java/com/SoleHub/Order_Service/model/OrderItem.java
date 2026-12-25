package com.SoleHub.Order_Service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "variant_id", nullable = false)
    private UUID variantId;

    @Column(name = "warehouse_code", nullable = false, length = 40)
    private String warehouseCode;

    @Column(name = "reservation_reference", nullable = false, length = 100)
    private String reservationReference;

    @Column(name = "inventory_reservation_id")
    private UUID inventoryReservationId;

    @Column(nullable = false, length = 80)
    private String sku;

    @Column(nullable = false, length = 20)
    private String size;

    @Column(nullable = false, length = 50)
    private String color;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    protected OrderItem() { }

    public OrderItem(UUID id, UUID productId, UUID variantId, String warehouseCode,
                     String reservationReference, String sku, String size, String color,
                     BigDecimal unitPrice, int quantity) {
        this.id = id;
        this.productId = productId;
        this.variantId = variantId;
        this.warehouseCode = warehouseCode;
        this.reservationReference = reservationReference;
        this.sku = sku;
        this.size = size;
        this.color = color;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public void setOrder(CustomerOrder order) { this.order = order; }
    public UUID getProductId() { return productId; }
    public UUID getVariantId() { return variantId; }
    public String getWarehouseCode() { return warehouseCode; }
    public String getReservationReference() { return reservationReference; }
    public UUID getInventoryReservationId() { return inventoryReservationId; }
    public void setInventoryReservationId(UUID id) { this.inventoryReservationId = id; }
    public String getSku() { return sku; }
    public String getSize() { return size; }
    public String getColor() { return color; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
