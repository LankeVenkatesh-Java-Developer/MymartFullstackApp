package com.mymart.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private String name;
    private String slug;
    private String description;
    private String shortDescription;
    private String sku;
    private Long categoryId;
    private String category;
    private Long sellerId;
    private String brand;
    private BigDecimal taxPercent;
    private BigDecimal weight;
    private String dimensions;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private BigDecimal discount;
    private Integer stockQuantity;
    private Integer minStockLevel;
    private List<String> images;
    private String primaryImage;
    private Map<String, String> specifications;
    private BigDecimal rating;
    private Integer reviewCount;
    private String status;
    private boolean featured;
    private boolean trending;
    private boolean bestSeller;
    private boolean latest;
    private boolean inStock;
    private LocalDateTime createdAt;
}
