package com.SoleHub.ProductService.controller;

import com.SoleHub.ProductService.dto.request.ProductImageRequest;
import com.SoleHub.ProductService.dto.response.ProductImageResponse;
import com.SoleHub.ProductService.service.ProductImageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products/{productId}/images")
public class ProductImageController {
    private final ProductImageService service;
    public ProductImageController(ProductImageService service) { this.service = service; }
    @GetMapping
    public List<ProductImageResponse> getAll(@PathVariable UUID productId) { return service.getAll(productId); }
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductImageResponse> create(@PathVariable UUID productId, @Valid @ModelAttribute ProductImageRequest request) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(productId, request));
    }
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE) public ProductImageResponse update(@PathVariable UUID productId, @PathVariable UUID id, @Valid @ModelAttribute ProductImageRequest request) throws IOException {
        return service.update(productId, id, request);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID productId, @PathVariable UUID id) { service.delete(productId, id); }
}
