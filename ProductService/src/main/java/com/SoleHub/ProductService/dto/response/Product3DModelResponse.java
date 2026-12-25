package com.SoleHub.ProductService.dto.response;

import java.util.UUID;

public record Product3DModelResponse(UUID id, String modelUrl, String format,
                                     String thumbnailUrl, Long fileSize, boolean enabled) {}
