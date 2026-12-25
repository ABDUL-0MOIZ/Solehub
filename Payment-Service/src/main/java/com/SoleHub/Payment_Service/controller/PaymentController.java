package com.SoleHub.Payment_Service.controller;

import com.SoleHub.Payment_Service.dto.CreatePaymentRequest;
import com.SoleHub.Payment_Service.dto.PaymentResponse;
import com.SoleHub.Payment_Service.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse pay(@AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreatePaymentRequest request) {
        return service.pay(jwt.getSubject(), authorization, key, request);
    }

    @GetMapping("/me")
    public List<PaymentResponse> mine(@AuthenticationPrincipal Jwt jwt) { return service.mine(jwt.getSubject()); }

    @GetMapping("/{paymentId}")
    public PaymentResponse get(@PathVariable UUID paymentId, @AuthenticationPrincipal Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        boolean staff = "ADMIN".equalsIgnoreCase(role) || "EMPLOYEE".equalsIgnoreCase(role);
        return service.get(paymentId, jwt.getSubject(), staff);
    }
}
