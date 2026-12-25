package com.SoleHub.ProductService.Repository;

import com.SoleHub.ProductService.Model.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {
    List<ProductVariant> findByProductId(UUID productId);
    long deleteByProductId(UUID productId);
    boolean existsBySku(String sku);
}
