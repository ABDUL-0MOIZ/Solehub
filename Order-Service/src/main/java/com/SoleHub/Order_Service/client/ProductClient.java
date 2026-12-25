package com.SoleHub.Order_Service.client;

import com.SoleHub.Order_Service.dto.ProductVariantResponse;
import com.SoleHub.Order_Service.dto.ProductResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "product-service")
public interface ProductClient {
    @GetMapping("/api/v1/products/{productId}")
    ProductResponse getProduct(@PathVariable UUID productId);

    @GetMapping("/api/v1/products/{productId}/variants")
    List<ProductVariantResponse> getVariants(@PathVariable UUID productId);
}
