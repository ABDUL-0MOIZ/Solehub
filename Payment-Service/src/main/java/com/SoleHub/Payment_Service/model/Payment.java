package com.SoleHub.Payment_Service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {
    @Id private UUID id;
    @Column(nullable = false) private UUID orderId;
    @Column(nullable = false, length = 320) private String customerEmail;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 100) private String idempotencyKey;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private PaymentStatus status;
    @Column(length = 200) private String providerReference;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;

    protected Payment() { }
    public Payment(UUID id, UUID orderId, String customerEmail, BigDecimal amount, String idempotencyKey) {
        this.id = id; this.orderId = orderId; this.customerEmail = customerEmail; this.amount = amount;
        this.idempotencyKey = idempotencyKey; this.status = PaymentStatus.PROCESSING;
        this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void complete(PaymentStatus status, String providerReference) {
        this.status = status; this.providerReference = providerReference; this.updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getOrderId() { return orderId; }
    public String getCustomerEmail() { return customerEmail; }
    public BigDecimal getAmount() { return amount; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public PaymentStatus getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
