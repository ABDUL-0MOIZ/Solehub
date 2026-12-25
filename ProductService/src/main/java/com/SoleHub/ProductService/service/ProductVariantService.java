package com.SoleHub.ProductService.service;

import com.SoleHub.ProductService.Model.Product;
import com.SoleHub.ProductService.Model.ProductVariant;
import com.SoleHub.ProductService.Repository.ProductRepository;
import com.SoleHub.ProductService.Repository.ProductVariantRepository;
import com.SoleHub.ProductService.dto.request.ProductVariantRequest;
import com.SoleHub.ProductService.dto.response.ProductVariantResponse;
import com.SoleHub.ProductService.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProductVariantService {
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;

    public ProductVariantService(ProductRepository productRepository, ProductVariantRepository variantRepository) {
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductVariantResponse> getAll(UUID productId) {
        findProduct(productId);

        return variantRepository.findByProductId(productId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ProductVariantResponse create(UUID productId, ProductVariantRequest request) {
        if (variantRepository.existsBySku(request.sku())) {
            throw new IllegalArgumentException("SKU already exists: " + request.sku());
        }
        ProductVariant variant = new ProductVariant();
        variant.setProduct(findProduct(productId));
        apply(request, variant);
        return toResponse(variantRepository.save(variant));
    }

    @Transactional
    public ProductVariantResponse update(UUID productId, UUID id, ProductVariantRequest request) {
        ProductVariant variant = findVariant(productId, id);
        if (!variant.getSku().equals(request.sku()) && variantRepository.existsBySku(request.sku())) {
            throw new IllegalArgumentException("SKU already exists: " + request.sku());
        }
        apply(request, variant);
        return toResponse(variantRepository.save(variant));
    }

    @Transactional
    public void delete(UUID productId, UUID id) {
        variantRepository.delete(findVariant(productId, id));
    }

    private void apply(ProductVariantRequest request, ProductVariant variant) {
        variant.setSku(request.sku());
        variant.setSize(request.size());
        variant.setColor(request.color());
        variant.setColorCode(request.colorCode());
        variant.setPrice(request.price());
        variant.setActive(request.active() == null || request.active());
    }

    private Product findProduct(UUID id) {
        return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }
    private ProductVariant findVariant(UUID productId, UUID id) {
        ProductVariant variant = variantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant", id));
        if (!variant.getProduct().getId().equals(productId)) throw new ResourceNotFoundException("Product variant", id);
        return variant;
    }
    private ProductVariantResponse toResponse(ProductVariant variant) {
        return new ProductVariantResponse(variant.getId(), variant.getSku(), variant.getSize(), variant.getColor(),
                variant.getColorCode(), variant.getPrice(), variant.isActive());
    }
}
