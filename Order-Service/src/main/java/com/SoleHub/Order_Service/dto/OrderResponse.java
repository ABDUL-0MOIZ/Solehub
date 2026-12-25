package com.SoleHub.Order_Service.dto;

import com.SoleHub.Order_Service.model.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(UUID id, String customerEmail, OrderStatus status,
                            BigDecimal totalAmount, Instant createdAt, Instant updatedAt,
                            List<OrderItemResponse> items) { }
