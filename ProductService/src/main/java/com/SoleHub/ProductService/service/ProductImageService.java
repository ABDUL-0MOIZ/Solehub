package com.SoleHub.ProductService.service;

import com.SoleHub.ProductService.Model.Product;
import com.SoleHub.ProductService.Model.ProductImage;
import com.SoleHub.ProductService.Repository.ProductImageRepository;
import com.SoleHub.ProductService.Repository.ProductRepository;
import com.SoleHub.ProductService.dto.request.ProductImageRequest;
import com.SoleHub.ProductService.dto.response.ProductImageResponse;
import com.SoleHub.ProductService.exception.ResourceNotFoundException;
import com.SoleHub.ProductService.media.MediaStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class ProductImageService {
    private final ProductRepository productRepository;
    private final ProductImageRepository imageRepository;
    private final MediaStorageService mediaStorageService;

    public ProductImageService(ProductRepository productRepository, ProductImageRepository imageRepository,
                               MediaStorageService mediaStorageService) {
        this.productRepository = productRepository;
        this.imageRepository = imageRepository;
        this.mediaStorageService = mediaStorageService;
    }
    @Transactional(readOnly = true)
    public List<ProductImageResponse> getAll(UUID productId) {
        findProduct(productId);
        return imageRepository.findByProductIdOrderBySortOrderAsc(productId).stream().map(this::toResponse).toList();
    }
    @Transactional
    public ProductImageResponse create(UUID productId, ProductImageRequest request) throws IOException {
        if (request.getImage() == null || request.getImage().isEmpty()) throw new IllegalArgumentException("Image file is required");
        ProductImage image = new ProductImage();
        image.setProduct(findProduct(productId));
        image.setUrl(mediaStorageService.uploadImage(request.getImage(), "solehub/products"));
        apply(request, image);
        return toResponse(imageRepository.save(image));
    }
    @Transactional
    public ProductImageResponse update(UUID productId, UUID id, ProductImageRequest request) throws IOException {
        ProductImage image = findImage(productId, id);
        if (request.getImage() != null && !request.getImage().isEmpty()) image.setUrl(mediaStorageService.uploadImage(request.getImage(), "solehub/products"));
        apply(request, image);
        return toResponse(imageRepository.save(image));
    }
    @Transactional
    public void delete(UUID productId, UUID id) { imageRepository.delete(findImage(productId, id)); }
    private void apply(ProductImageRequest request, ProductImage image) {
        if (request.getAltText() != null) image.setAltText(request.getAltText());
        if (request.getSortOrder() != null) image.setSortOrder(request.getSortOrder());
        if (Boolean.TRUE.equals(request.getPrimary())) {
            imageRepository.findByProductIdOrderBySortOrderAsc(image.getProduct().getId()).forEach(existing -> existing.setPrimary(false));
            image.setPrimary(true);
        } else if (request.getPrimary() != null) image.setPrimary(false);
    }
    private Product findProduct(UUID id) { return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id)); }
    private ProductImage findImage(UUID productId, UUID id) {
        ProductImage image = imageRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product image", id));
        if (!image.getProduct().getId().equals(productId)) throw new ResourceNotFoundException("Product image", id);
        return image;
    }
    private ProductImageResponse toResponse(ProductImage image) {
        return new ProductImageResponse(image.getId(), image.getUrl(), image.getAltText(), image.getSortOrder(), image.isPrimary(),
                image.getVariant() == null ? null : image.getVariant().getId());
    }
}
