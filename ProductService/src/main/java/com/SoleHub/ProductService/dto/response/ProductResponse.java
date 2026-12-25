package com.SoleHub.ProductService.dto.response;

import java.math.BigDecimal;
import java.util.UUID;
import java.time.Instant;

public record ProductResponse(
        UUID id,
        String name,
        String slug,
        String description,
        BigDecimal price,
        UUID brandId,
        String brandName,
        UUID categoryId,
        String categoryName,
        String status,
        Instant createdAt,
        Instant updatedAt
) {}
