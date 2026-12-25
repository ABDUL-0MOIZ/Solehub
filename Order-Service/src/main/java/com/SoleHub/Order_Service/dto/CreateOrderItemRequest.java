package com.SoleHub.Order_Service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateOrderItemRequest(
        @NotNull UUID productId,
        @NotNull UUID variantId,
        @NotBlank String warehouseCode,
        @Min(1) int quantity) { }
