package com.SoleHub.ProductService.Model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;


@Entity
@Data
@Table(name = "Products" ,indexes = {

        @Index(name = "idx_products_status", columnList = "status"),
        @Index(name = "idx_products_brand", columnList = "brand_id")
}
)
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
@Column(nullable = false, length = 150)
private String name;
@Column(name = "slug",nullable = false,unique = true,length = 150)
    private String slug;
@Column(nullable = false,columnDefinition = "Text")
private String description;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "brand_id")
private Brand brand;
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "category_id")
private Category category;
@Column(name = "base_price", nullable = false, precision = 12, scale = 2)
private BigDecimal basePrice;
@Column(name="updated_at", nullable = false)
private Instant updatedAt;
@Column(name = "created_at", nullable = false, updatable = false)
private Instant createdAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status = ProductStatus.DRAFT;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

}
