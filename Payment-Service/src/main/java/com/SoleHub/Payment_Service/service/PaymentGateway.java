package com.SoleHub.Payment_Service.service;

import java.math.BigDecimal;

/** Provider boundary: replace the demo implementation with a real PSP adapter. */
public interface PaymentGateway {
    GatewayResult charge(String paymentMethodToken, BigDecimal amount, String idempotencyKey);
    record GatewayResult(boolean approved, String reference) { }
}
