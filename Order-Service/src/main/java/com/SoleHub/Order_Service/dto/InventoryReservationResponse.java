package com.SoleHub.Order_Service.dto;

import java.time.Instant;
import java.util.UUID;

public record InventoryReservationResponse(UUID id, String referenceId, UUID variantId,
                                           String warehouseCode, int quantity, String status,
                                           Instant createdAt, Instant expiresAt) { }
