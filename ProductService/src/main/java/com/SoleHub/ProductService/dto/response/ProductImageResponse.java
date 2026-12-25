package com.SoleHub.ProductService.dto.response;

import java.util.UUID;

public record ProductImageResponse(UUID id, String url, String altText, int sortOrder,
                                   boolean primary, UUID variantId) {}
