package com.SoleHub.ProductService.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Component
@Data
public class BrandUpdateRequest {
    @NotNull(message = "Brand id is Required!")
    UUID id;
    @NotBlank(message = "Name is Required")
    String name;
    @NotNull
    Boolean isActive;
    @NotEmpty(message = "Brand Image or logo is required!")
    private MultipartFile file;
}
