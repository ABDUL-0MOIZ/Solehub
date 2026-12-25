package com.SoleHub.Order_Service.controller;

import com.SoleHub.Order_Service.config.InternalServiceTokenValidator;
import com.SoleHub.Order_Service.dto.OrderResponse;
import com.SoleHub.Order_Service.service.OrderService;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Private service-to-service operations; this path is deliberately not routed by the public gateway. */
@RestController
@RequestMapping("/internal/orders")
public class InternalOrderController {
    private final OrderService orders;
    private final InternalServiceTokenValidator tokenValidator;

    public InternalOrderController(OrderService orders, InternalServiceTokenValidator tokenValidator) {
        this.orders = orders; this.tokenValidator = tokenValidator;
    }

    @PostMapping("/{orderId}/fulfill")
    public OrderResponse fulfillAfterPayment(@PathVariable UUID orderId,
            @RequestHeader(value = "X-Internal-Service-Token", required = false) String token) {
        tokenValidator.requireValid(token);
        return orders.fulfill(orderId);
    }
}
