package com.SoleHub.ProductService.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.UUID;

@Data
public class CategoryRequest {
    @NotBlank(message = "Name is Required")
    private String name;
    private UUID parentId;
    private String imageUrl;
}
