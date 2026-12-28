package com.mymart.product.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "short_description", length = 500)
    private String shortDescription;

    @Column(nullable = false, unique = true, length = 80)
    private String sku;

    /**
     * References categories.id owned by category-service.
     * No JPA relationship - ID reference only (database-per-service rule).
     */
    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    /**
     * References sellers.id owned by seller-service. NULL means the product is
     * platform/admin-owned. No JPA relationship - ID reference only.
     */
    @Column(name = "seller_id")
    private Long sellerId;

    @Column(length = 100)
    private String brand;

    @Column(name = "tax_percent", precision = 5, scale = 2)
    private BigDecimal taxPercent;

    @Column(precision = 10, scale = 3)
    private BigDecimal weight;

    @Column(length = 100)
    private String dimensions;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "original_price", precision = 10, scale = 2)
    private BigDecimal originalPrice;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(name = "min_stock_level", nullable = false)
    private int minStockLevel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<String> images;

    @Column(name = "primary_image_url", length = 500)
    private String primaryImage;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private Map<String, String> specifications;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "is_featured", nullable = false)
    private boolean featured;

    @Column(name = "is_trending", nullable = false)
    private boolean trending;

    @Column(name = "is_best_seller", nullable = false)
    private boolean bestSeller;

    @Column(name = "is_latest", nullable = false)
    private boolean latest;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal rating;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    @Version
    @Column(nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = "ACTIVE";
        if (this.rating == null) this.rating = BigDecimal.ZERO;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public BigDecimal getDiscountPercent() {
        if (originalPrice == null || originalPrice.compareTo(price) <= 0) {
            return BigDecimal.ZERO;
        }
        return originalPrice.subtract(price)
                .multiply(BigDecimal.valueOf(100))
                .divide(originalPrice, 0, java.math.RoundingMode.HALF_UP);
    }

    public boolean isInStock() {
        return stockQuantity > 0;
    }
}
