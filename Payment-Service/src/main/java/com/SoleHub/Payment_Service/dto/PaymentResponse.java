package com.SoleHub.Payment_Service.dto;

import com.SoleHub.Payment_Service.model.Payment;
import com.SoleHub.Payment_Service.model.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(UUID id, UUID orderId, BigDecimal amount, PaymentStatus status,
                              String providerReference, Instant createdAt, Instant updatedAt) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getOrderId(), p.getAmount(), p.getStatus(),
                p.getProviderReference(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
