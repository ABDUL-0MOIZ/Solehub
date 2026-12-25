package com.SoleHub.Payment_Service.service;

import com.SoleHub.Payment_Service.client.OrderClient;
import com.SoleHub.Payment_Service.dto.CreatePaymentRequest;
import com.SoleHub.Payment_Service.dto.OrderSnapshot;
import com.SoleHub.Payment_Service.dto.PaymentResponse;
import com.SoleHub.Payment_Service.model.Payment;
import com.SoleHub.Payment_Service.model.PaymentStatus;
import com.SoleHub.Payment_Service.repository.PaymentRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final OrderClient orders;
    private final PaymentGateway gateway;
    private final String internalToken;

    public PaymentService(PaymentRepository payments, OrderClient orders, PaymentGateway gateway,
            @Value("${solehub.security.internal-service-token:}") String internalToken) {
        this.payments = payments; this.orders = orders; this.gateway = gateway; this.internalToken = internalToken;
    }

    public PaymentResponse pay(String email, String jwt, String key, CreatePaymentRequest request) {
        if (key == null || key.isBlank() || key.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key is required (max 100 characters)");
        }
        Payment payment = payments.findByCustomerEmailAndIdempotencyKey(email, key).orElse(null);
        if (payment != null) {
            if (!payment.getOrderId().equals(request.orderId()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This Idempotency-Key belongs to another order");
            if (payment.getStatus() == PaymentStatus.PROCESSING)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment is already processing; retry shortly");
            if (payment.getStatus() == PaymentStatus.SUCCEEDED) finishOrder(payment, jwt);
            return PaymentResponse.from(payment);
        }

        OrderSnapshot order = orders.getOrder(request.orderId(), jwt);
        if (!email.equalsIgnoreCase(order.customerEmail())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!"RESERVED".equals(order.status()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment requires an order with RESERVED inventory");

        payment = payments.saveAndFlush(new Payment(UUID.randomUUID(), order.id(), email,
                order.totalAmount(), key));
        PaymentGateway.GatewayResult result = gateway.charge(request.paymentMethodToken(), payment.getAmount(), key);
        payment.complete(result.approved() ? PaymentStatus.SUCCEEDED : PaymentStatus.DECLINED, result.reference());
        payment = payments.save(payment);
        if (result.approved()) finishOrder(payment, jwt);
        return PaymentResponse.from(payment);
    }

    public List<PaymentResponse> mine(String email) {
        return payments.findTop50ByCustomerEmailOrderByCreatedAtDesc(email).stream().map(PaymentResponse::from).toList();
    }

    public PaymentResponse get(UUID paymentId, String email, boolean staff) {
        Payment payment = payments.findById(paymentId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!staff && !payment.getCustomerEmail().equalsIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return PaymentResponse.from(payment);
    }

    private void finishOrder(Payment payment, String jwt) {
        if (internalToken.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Payment completed, but internal order fulfillment is not configured");
        // Safe to retry: Order Service fulfillment and inventory commit are idempotent.
        orders.fulfillAfterPayment(payment.getOrderId(), jwt, internalToken);
    }
}
