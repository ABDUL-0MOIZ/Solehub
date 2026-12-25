package com.SoleHub.ProductService.dto.request;

import com.SoleHub.ProductService.Model.ProductStatus;
import jakarta.validation.constraints.NotNull;

public record ProductStatusRequest(@NotNull ProductStatus status) {}
