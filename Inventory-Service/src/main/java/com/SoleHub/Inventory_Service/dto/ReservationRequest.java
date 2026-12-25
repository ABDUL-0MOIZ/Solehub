package com.SoleHub.Inventory_Service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Future;
import java.time.Instant;

public record ReservationRequest(@NotBlank String referenceId, @NotBlank String warehouseCode,
                                 @Min(1) int quantity, @Future Instant expiresAt) {}
