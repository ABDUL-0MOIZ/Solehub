package com.SoleHub.Inventory_Service.dto;

import java.time.Instant;
import java.util.UUID;

public record StockResponse(UUID id, UUID productId, UUID variantId, String sku,
                            String warehouseCode, int quantityOnHand, int quantityReserved,
                            int availableQuantity, long version, Instant updatedAt) {}
