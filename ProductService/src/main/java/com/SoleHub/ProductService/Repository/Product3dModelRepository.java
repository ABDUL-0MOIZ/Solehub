package com.SoleHub.ProductService.Repository;

import com.SoleHub.ProductService.Model.Product3DModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.Optional;

public interface Product3dModelRepository extends JpaRepository<Product3DModel, UUID> {
    Optional<Product3DModel> findByProductId(UUID productId);
    long deleteByProductId(UUID productId);
}
