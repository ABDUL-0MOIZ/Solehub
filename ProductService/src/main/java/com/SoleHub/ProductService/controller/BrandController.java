package com.SoleHub.ProductService.controller;

import com.SoleHub.ProductService.dto.request.BrandRequest;
import com.SoleHub.ProductService.dto.request.BrandUpdateRequest;
import com.SoleHub.ProductService.dto.response.BrandResponse;
import com.SoleHub.ProductService.media.MediaStorageService;
import com.SoleHub.ProductService.service.BrandService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/brands")
public class BrandController {
    private final BrandService brandService;
    private final MediaStorageService mediaService;
    public BrandController(BrandService brandService,MediaStorageService mediaService){
        this.mediaService=mediaService;
        this.brandService=brandService;
    }
    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> createBrand(@ModelAttribute @Valid BrandRequest request){
        try {
            String url= mediaService.uploadImage(request.getImage());
            return ResponseEntity.status(HttpStatus.CREATED).body(brandService.createBrand(request,url));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    @PutMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> updateBrand(@ModelAttribute @Valid BrandUpdateRequest request){

        try {
            String url= mediaService.uploadImage(request.getFile());
            return ResponseEntity.ok(brandService.updateBrand(request,url));

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }
    @GetMapping
    public List<BrandResponse> getAll() {
        return brandService.getAll();
    }
    @GetMapping("/{id}")
    public BrandResponse getById(@PathVariable UUID id) {
        return brandService.findByID(id);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBrand(@PathVariable UUID id){
        brandService.deleteBrand(id);
        return ResponseEntity.noContent().build();
    }

}
