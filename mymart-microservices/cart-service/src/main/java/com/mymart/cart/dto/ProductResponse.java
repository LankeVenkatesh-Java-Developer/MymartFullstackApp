package com.mymart.cart.dto;

import com.mymart.cart.client.dto.ProductSummary;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Cart-local copy of the product response shape so the frontend contract
 * is preserved without a dependency on product-service classes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private String name;
    private String slug;
    private String description;
    private String sku;
    private Long categoryId;
    private String category;
    private String brand;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer discount;
    private Integer stockQuantity;
    private List<String> images;
    private Map<String, String> specifications;
    private BigDecimal rating;
    private Integer reviewCount;
    private String status;
    private Boolean featured;
    private Boolean trending;
    private Boolean bestSeller;
    private Boolean latest;
    private Boolean inStock;
    private LocalDateTime createdAt;

    public static ProductResponse fromSummary(ProductSummary s) {
        if (s == null) return null;
        Integer discount = null;
        if (s.getOriginalPrice() != null && s.getOriginalPrice().compareTo(BigDecimal.ZERO) > 0
                && s.getPrice() != null) {
            discount = s.getOriginalPrice().subtract(s.getPrice())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(s.getOriginalPrice(), 0, RoundingMode.HALF_UP)
                    .intValue();
        }
        boolean inStock = "ACTIVE".equals(s.getStatus()) && s.getStockQuantity() > 0;
        return ProductResponse.builder()
                .id(s.getId())
                .name(s.getName())
                .slug(s.getSlug())
                .sku(s.getSku())
                .categoryId(s.getCategoryId())
                .brand(s.getBrand())
                .price(s.getPrice())
                .originalPrice(s.getOriginalPrice())
                .discount(discount)
                .stockQuantity(s.getStockQuantity())
                .images(s.getImages())
                .status(s.getStatus())
                .inStock(inStock)
                .build();
    }
}
