package com.SoleHub.ProductService.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductVariantResponse(UUID id, String sku, String size, String color,
                                     String colorCode, BigDecimal price, boolean active) {}
