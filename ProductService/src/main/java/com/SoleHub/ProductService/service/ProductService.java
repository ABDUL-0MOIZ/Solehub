package com.SoleHub.ProductService.service;

import com.SoleHub.ProductService.Model.Brand;
import com.SoleHub.ProductService.Model.Category;
import com.SoleHub.ProductService.Model.Product;
import com.SoleHub.ProductService.Repository.BrandRepository;
import com.SoleHub.ProductService.Repository.CategoryRepository;
import com.SoleHub.ProductService.Repository.ProductRepository;
import com.SoleHub.ProductService.Repository.ProductImageRepository;
import com.SoleHub.ProductService.Repository.ProductVariantRepository;
import com.SoleHub.ProductService.Repository.Product3dModelRepository;
import com.SoleHub.ProductService.Model.ProductStatus;
import com.SoleHub.ProductService.dto.request.ProductRequest;
import com.SoleHub.ProductService.dto.request.ProductStatusRequest;
import com.SoleHub.ProductService.dto.response.ProductResponse;
import com.SoleHub.ProductService.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.UUID;
import java.util.Locale;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final Product3dModelRepository modelRepository;

    public ProductService(ProductRepository productRepository, BrandRepository brandRepository,
                          CategoryRepository categoryRepository, ProductVariantRepository variantRepository,
                          ProductImageRepository imageRepository, Product3dModelRepository modelRepository) {
        this.productRepository = productRepository;
        this.brandRepository = brandRepository;
        this.categoryRepository = categoryRepository;
        this.variantRepository = variantRepository;
        this.imageRepository = imageRepository;
        this.modelRepository = modelRepository;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(String query, UUID brandId, UUID categoryId,
                                                 ProductStatus status, Pageable pageable) {
        Specification<Product> specification = (root, queryRoot, criteriaBuilder) -> criteriaBuilder.conjunction();
        if (query != null && !query.isBlank()) specification = specification.and((root, q, cb) ->
                cb.like(cb.lower(root.get("name")), "%" + query.toLowerCase(Locale.ROOT) + "%"));
        if (brandId != null) specification = specification.and((root, q, cb) -> cb.equal(root.get("brand").get("id"), brandId));
        if (categoryId != null) specification = specification.and((root, q, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        if (status != null) specification = specification.and((root, q, cb) -> cb.equal(root.get("status"), status));
        return productRepository.findAll(specification, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(UUID id) {
        return toResponse(findProduct(id));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product();
        apply(request, product);
        product.setSlug(slugify(request.name()) + "-" + UUID.randomUUID().toString().substring(0, 8));
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(UUID id, ProductRequest request) {
        Product product = findProduct(id);
        apply(request, product);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(UUID id) {
        Product product = findProduct(id);
        imageRepository.deleteByProductId(id);
        variantRepository.deleteByProductId(id);
        modelRepository.deleteByProductId(id);
        productRepository.delete(product);
    }

    @Transactional
    public ProductResponse updateStatus(UUID id, ProductStatusRequest request) {
        Product product = findProduct(id);
        product.setStatus(request.status());
        return toResponse(productRepository.save(product));
    }

    private Product findProduct(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private void apply(ProductRequest request, Product product) {
        Brand brand = brandRepository.findById(request.brandId())
                .orElseThrow(() -> new ResourceNotFoundException("Brand", request.brandId()));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.categoryId()));
        product.setName(request.name());
        product.setDescription(request.description());
        product.setBasePrice(request.price());
        product.setBrand(brand);
        product.setCategory(category);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getSlug(),
                product.getDescription(), product.getBasePrice(), product.getBrand().getId(), product.getBrand().getName(),
                product.getCategory().getId(), product.getCategory().getName(), product.getStatus().name(),
                product.getCreatedAt(), product.getUpdatedAt());
    }

    private String slugify(String name) {
        return name.toLowerCase(Locale.ROOT).trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
