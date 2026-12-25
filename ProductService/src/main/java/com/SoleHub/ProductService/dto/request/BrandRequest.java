package com.SoleHub.ProductService.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
@Component
@Data
public class BrandRequest {
    @NotBlank(message = "name is Required")
    private String name;
    @NotNull
    private MultipartFile image;
}
