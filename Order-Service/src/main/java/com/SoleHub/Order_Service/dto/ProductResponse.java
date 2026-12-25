package com.SoleHub.Order_Service.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(UUID id, String name, String slug, String description,
                              BigDecimal price, UUID brandId, String brandName,
                              UUID categoryId, String categoryName, String status,
                              Instant createdAt, Instant updatedAt) { }
