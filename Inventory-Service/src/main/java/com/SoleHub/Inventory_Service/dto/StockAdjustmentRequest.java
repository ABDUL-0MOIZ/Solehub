package com.SoleHub.Inventory_Service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequest(@NotNull Integer delta, @NotBlank String reason,
                                     @NotBlank String referenceId) {}
