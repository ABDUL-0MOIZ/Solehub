package com.SoleHub.ProductService.service;

import com.SoleHub.ProductService.Model.Category;
import com.SoleHub.ProductService.Repository.CategoryRepository;
import com.SoleHub.ProductService.dto.request.CategoryRequest;
import com.SoleHub.ProductService.dto.request.CategoryUpdateRequest;
import com.SoleHub.ProductService.dto.response.CategoryResponse;
import com.SoleHub.ProductService.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {
private final CategoryRepository categoryRepo;
public CategoryService(CategoryRepository categoryRepo){
    this.categoryRepo=categoryRepo;
}
@Transactional(readOnly = true)
public List<CategoryResponse> getAll(){
    return categoryRepo.findAll().stream().map(this::toResponse).toList();
}
@Transactional(readOnly = true)
public CategoryResponse getById(java.util.UUID id) {
    return toResponse(findCategory(id));
}
@Transactional
public CategoryResponse addCategory(CategoryRequest request){
    Category category=new Category();
    category.setName(request.getName());
    category.setImageUrl(request.getImageUrl());
    category.setParent(parentFor(request.getParentId(), null));
    return toResponse(categoryRepo.save(category));
}
@Transactional
public CategoryResponse update(java.util.UUID id, CategoryUpdateRequest request){
    Category category = findCategory(id);
category.setName(request.getName());
category.setActive(request.isActive());
category.setImageUrl(request.getImageUrl());
    category.setParent(parentFor(request.getParentId(), category.getId()));
    return toResponse(categoryRepo.save(category));

}
@Transactional
public void delete(java.util.UUID id) {
    categoryRepo.delete(findCategory(id));
}

private Category findCategory(java.util.UUID id) {
    return categoryRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Category", id));
}

private Category parentFor(java.util.UUID parentId, java.util.UUID categoryId) {
    if (parentId == null) {
        return null;
    }
    if (parentId.equals(categoryId)) {
        throw new IllegalArgumentException("A category cannot be its own parent");
    }
    return findCategory(parentId);
}

private CategoryResponse toResponse(Category category) {
    return new CategoryResponse(category.getId(), category.getName(),
            category.getParent() == null ? null : category.getParent().getId(),
            category.getImageUrl(), category.isActive());
}

}
