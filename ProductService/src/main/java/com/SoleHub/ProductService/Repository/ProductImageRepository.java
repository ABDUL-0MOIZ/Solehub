package com.SoleHub.ProductService.Repository;

import com.SoleHub.ProductService.Model.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, UUID> {
    List<ProductImage> findByProductIdOrderBySortOrderAsc(UUID productId);
    long deleteByProductId(UUID productId);
}
