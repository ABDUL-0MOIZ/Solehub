package com.SoleHub.ProductService.controller;

import com.SoleHub.ProductService.dto.request.Product3DModelRequest;
import com.SoleHub.ProductService.dto.response.Product3DModelResponse;
import com.SoleHub.ProductService.service.Product3DModelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products/{productId}/3d-model")
public class Product3DModelController {
    private final Product3DModelService service;
    public Product3DModelController(Product3DModelService service) {
        this.service = service;
    }
    @GetMapping
    public Product3DModelResponse get(@PathVariable UUID productId) {
        return service.get(productId);
    }
    @PutMapping public Product3DModelResponse upsert(@PathVariable UUID productId, @Valid @RequestBody Product3DModelRequest request) {
        return service.upsert(productId, request);
    }
    @DeleteMapping @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID productId) {
        service.delete(productId);
    }
}
