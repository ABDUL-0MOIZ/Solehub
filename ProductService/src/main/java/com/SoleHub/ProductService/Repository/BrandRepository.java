package com.SoleHub.ProductService.Repository;

import com.SoleHub.ProductService.Model.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BrandRepository extends JpaRepository<Brand, UUID> {
    Optional<Brand> findByName(String Name);
}
