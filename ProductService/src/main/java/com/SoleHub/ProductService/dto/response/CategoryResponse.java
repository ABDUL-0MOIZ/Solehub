package com.SoleHub.ProductService.dto.response;

import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        UUID parentId,
        String imageUrl,
        boolean active
) {}
