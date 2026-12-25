package com.SoleHub.Payment_Service.service;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Local-only simulator. demo_approved succeeds; any other demo token is declined. */
@Component
@ConditionalOnProperty(name = "solehub.payment.provider", havingValue = "demo", matchIfMissing = true)
public class DemoPaymentGateway implements PaymentGateway {
    @Override
    public GatewayResult charge(String token, BigDecimal amount, String idempotencyKey) {
        boolean approved = "demo_approved".equals(token);
        return new GatewayResult(approved, "demo_" + UUID.nameUUIDFromBytes(idempotencyKey.getBytes()).toString());
    }
}
