package com.SoleHub.ProductService.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record Product3DModelRequest(
        @NotBlank String modelUrl,
        @NotBlank String format,
        String thumbnailUrl,
        Long fileSize,
        @NotNull Boolean enabled
) {}
