package com.SoleHub.Inventory_Service.dto;

import com.SoleHub.Inventory_Service.model.ReservationStatus;
import java.time.Instant;
import java.util.UUID;

public record ReservationResponse(UUID id, String referenceId, UUID variantId, String warehouseCode,
                                  int quantity, ReservationStatus status, Instant createdAt, Instant expiresAt) {}
