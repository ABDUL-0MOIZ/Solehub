package com.SoleHub.ProductService.Repository;

import com.SoleHub.ProductService.Model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
}
