package com.SoleHub.ProductService.service;

import com.SoleHub.ProductService.Model.Brand;
import com.SoleHub.ProductService.Repository.BrandRepository;
import com.SoleHub.ProductService.dto.request.BrandRequest;
import com.SoleHub.ProductService.dto.request.BrandUpdateRequest;
import com.SoleHub.ProductService.dto.response.BrandResponse;
import com.SoleHub.ProductService.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class BrandService {
    private final BrandRepository brandRepo;

    public BrandService(BrandRepository brandRepo) {
        this.brandRepo = brandRepo;
    }
    @Transactional(readOnly = true)
    public Page<BrandResponse> getByPages(int pageno, int pagesize){
        return brandRepo.findAll(PageRequest.of(pageno,pagesize)).map(this::toResponse);
    }
    @Transactional(readOnly = true)
    public List<BrandResponse> getAll(){

        return brandRepo.findAll().stream().map(this::toResponse).toList();
    }
    @Transactional(readOnly = true)
    public BrandResponse findByID(UUID id){
       return toResponse(findEntityById(id));

    }
    @Transactional
    public BrandResponse createBrand(BrandRequest req,String url){
        Brand brand=new Brand();
        brand.setName(req.getName());
        brand.setActive(true);
        brand.setLogoUrl(url);
        return toResponse(brandRepo.save(brand));



    }
    @Transactional
    public BrandResponse updateBrand(BrandUpdateRequest req, String url){
Brand brand = findEntityById(req.getId());
 brand.setName(req.getName());
 brand.setActive(req.getIsActive());
 brand.setLogoUrl(url);
 return toResponse(brandRepo.save(brand));
    }
    @Transactional
    public void deleteBrand(UUID id){
Brand brand = findEntityById(id);
    brandRepo.delete(brand);
    }
    private Brand findEntityById(UUID id) {
        return brandRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Brand", id));
    }
    private BrandResponse toResponse(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getLogoUrl(), brand.isActive());
    }
}
