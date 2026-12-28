package com.mymart.cart.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponUpsertRequest {

    @NotBlank(message = "Coupon code is required")
    @Size(max = 50)
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Code may only contain letters, digits, hyphens and underscores")
    private String code;

    @Size(max = 255)
    private String description;

    @NotBlank(message = "Discount type is required")
    @Pattern(regexp = "PERCENTAGE|FIXED", message = "Discount type must be PERCENTAGE or FIXED")
    private String discountType;

    @NotNull(message = "Discount value is required")
    @DecimalMin(value = "0.01", message = "Discount value must be positive")
    private BigDecimal discountValue;

    @DecimalMin(value = "0.00")
    private BigDecimal minOrderAmount;

    @DecimalMin(value = "0.00")
    private BigDecimal maxDiscount;

    private Integer usageLimit;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private Boolean active;
}
