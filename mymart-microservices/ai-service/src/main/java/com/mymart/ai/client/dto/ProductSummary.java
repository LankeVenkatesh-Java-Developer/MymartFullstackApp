package com.mymart.ai.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSummary {
    private Long id;
    private String name;
    private String slug;
    private String sku;
    private Long categoryId;
    private String brand;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private int stockQuantity;
    private List<String> images;
    private String primaryImage;
    private String status;
    private BigDecimal rating;
    private Integer reviewCount;
}
