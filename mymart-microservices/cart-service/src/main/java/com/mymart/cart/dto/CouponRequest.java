package com.mymart.cart.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CouponRequest {

    @NotBlank(message = "Coupon code is required")
    private String couponCode;
}
