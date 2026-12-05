package com.mymart.product.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(max = 200)
    private String name;

    private String description;

    @NotBlank(message = "SKU is required")
    @Size(max = 80)
    private String sku;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @Size(max = 100)
    private String brand;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal price;

    @DecimalMin(value = "0.00", message = "Original price cannot be negative")
    private BigDecimal originalPrice;

    @NotNull(message = "Stock quantity is required")
    @Min(value = 0, message = "Stock quantity cannot be negative")
    private Integer stockQuantity;

    private List<String> images;

    private Map<String, String> specifications;

    private String status;

    private Boolean featured;
    private Boolean trending;
    private Boolean bestSeller;
    private Boolean latest;
}
