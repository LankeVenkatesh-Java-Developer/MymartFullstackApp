package com.mymart.order.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * Feign client to cart-service for coupon validation/usage and cart clearing.
 */
@FeignClient(name = "cart-service", contextId = "orderCartClient",
        fallbackFactory = CartClientFallbackFactory.class)
public interface CartClient {

    @PostMapping("/internal/cart/coupons/validate")
    ApiResponse<Map<String, Object>> validateCoupon(@RequestBody Map<String, Object> body);

    @PostMapping("/internal/cart/coupons/{code}/use")
    ApiResponse<Void> useCoupon(@PathVariable("code") String code);

    @DeleteMapping("/internal/cart/{userId}")
    ApiResponse<Void> clearCart(@PathVariable("userId") Long userId);
}
