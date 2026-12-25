package com.SoleHub.Inventory_Service.dto;

import java.time.Instant;
import java.util.UUID;

public record MovementResponse(UUID id, UUID productId, UUID variantId, String warehouseCode,
                               String movementType, int quantityDelta, int quantityReservedDelta, int quantityOnHandAfter,
                               int quantityReservedAfter, String referenceId, String reason,
                               Instant occurredAt) {}
