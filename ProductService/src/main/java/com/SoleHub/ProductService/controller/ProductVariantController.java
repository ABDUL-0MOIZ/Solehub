package com.SoleHub.ProductService.controller;

import com.SoleHub.ProductService.dto.request.ProductVariantRequest;
import com.SoleHub.ProductService.dto.response.ProductVariantResponse;
import com.SoleHub.ProductService.service.ProductVariantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products/{productId}/variants")
public class ProductVariantController {
    private final ProductVariantService service;
    public ProductVariantController(ProductVariantService service) { this.service = service; }
    @GetMapping
    public List<ProductVariantResponse> getAll(@PathVariable UUID productId) {
        return service.getAll(productId); }
    @PostMapping
    public ResponseEntity<ProductVariantResponse> create(@PathVariable UUID productId, @Valid @RequestBody ProductVariantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(productId, request));
    }
    @PutMapping("/{id}")
    public ProductVariantResponse update(@PathVariable UUID productId, @PathVariable UUID id, @Valid @RequestBody ProductVariantRequest request) {
        return service.update(productId, id, request);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID productId, @PathVariable UUID id) { service.delete(productId, id); }
}
