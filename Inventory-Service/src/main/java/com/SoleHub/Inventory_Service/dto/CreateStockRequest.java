package com.SoleHub.Inventory_Service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateStockRequest(@NotNull UUID productId, @NotNull UUID variantId,
                                 @NotBlank String sku, @NotBlank String warehouseCode,
                                 @Min(0) int quantityOnHand) {}
