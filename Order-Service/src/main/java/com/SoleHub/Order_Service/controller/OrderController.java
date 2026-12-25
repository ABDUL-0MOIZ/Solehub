package com.SoleHub.Order_Service.controller;

import com.SoleHub.Order_Service.dto.CreateOrderRequest;
import com.SoleHub.Order_Service.dto.OrderResponse;
import com.SoleHub.Order_Service.service.OrderService;
import jakarta.validation.Valid;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) { this.orderService = orderService; }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                @RequestHeader("Idempotency-Key") String idempotencyKey,
                                                @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.placeOrder(jwt.getSubject(), idempotencyKey, request));
    }

    @GetMapping("/me")
    public Page<OrderResponse> myOrders(@AuthenticationPrincipal Jwt jwt,
                                        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
                                        Pageable pageable) {
        return orderService.listForCustomer(jwt.getSubject(), pageable);
    }

    @GetMapping
    public Page<OrderResponse> allOrders(@PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
                                         Pageable pageable) {
        return orderService.listAll(pageable);
    }

    @GetMapping("/{orderId}")
    public OrderResponse get(@PathVariable UUID orderId, @AuthenticationPrincipal Jwt jwt) {
        return orderService.getForCustomer(orderId, jwt.getSubject(), isStaff(jwt));
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable UUID orderId, @AuthenticationPrincipal Jwt jwt) {
        return orderService.cancel(orderId, jwt.getSubject(), isStaff(jwt));
    }

    private boolean isStaff(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        return role != null && (role.equalsIgnoreCase("ADMIN") || role.equalsIgnoreCase("EMPLOYEE"));
    }
}
