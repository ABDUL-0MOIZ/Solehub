package com.SoleHub.ProductService.dto.request;

import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class ProductImageRequest {
    private MultipartFile image;
    private String altText;
    @Min(0)
    private Integer sortOrder;
    private Boolean primary;
}
