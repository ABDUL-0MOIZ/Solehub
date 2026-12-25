package com.SoleHub.ProductService.service;

import com.SoleHub.ProductService.Model.Product;
import com.SoleHub.ProductService.Model.Product3DModel;
import com.SoleHub.ProductService.Repository.Product3dModelRepository;
import com.SoleHub.ProductService.Repository.ProductRepository;
import com.SoleHub.ProductService.dto.request.Product3DModelRequest;
import com.SoleHub.ProductService.dto.response.Product3DModelResponse;
import com.SoleHub.ProductService.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class Product3DModelService {
    private final ProductRepository productRepository;
    private final Product3dModelRepository modelRepository;
    public Product3DModelService(ProductRepository productRepository, Product3dModelRepository modelRepository) {
        this.productRepository = productRepository;
        this.modelRepository = modelRepository;
    }
    @Transactional(readOnly = true)
    public Product3DModelResponse get(UUID productId) { return toResponse(findByProduct(productId)); }
    @Transactional
    public Product3DModelResponse upsert(UUID productId, Product3DModelRequest request) {
        Product product = findProduct(productId);
        Product3DModel model = modelRepository.findByProductId(productId).orElseGet(() -> {
            Product3DModel created = new Product3DModel();
            created.setProduct(product);
            return created;
        });
        model.setModelUrl(request.modelUrl());
        model.setFormat(request.format().toUpperCase());
        model.setThumbnailUrl(request.thumbnailUrl());
        model.setFileSize(request.fileSize());
        model.setEnabled(request.enabled());
        return toResponse(modelRepository.save(model));
    }
    @Transactional
    public void delete(UUID productId) {
        modelRepository.delete(findByProduct(productId));
    }
    private Product findProduct(UUID id) { return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id)); }
    private Product3DModel findByProduct(UUID productId) {
        findProduct(productId);
        return modelRepository.findByProductId(productId).orElseThrow(() -> new ResourceNotFoundException("3D model for product", productId));
    }
    private Product3DModelResponse toResponse(Product3DModel model) {
        return new Product3DModelResponse(model.getId(), model.getModelUrl(), model.getFormat(), model.getThumbnailUrl(), model.getFileSize(), model.isEnabled());
    }
}
