package com.mymart.order.client;

import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class CartClientFallbackFactory implements FallbackFactory<CartClient> {

    @Override
    public CartClient create(Throwable cause) {
        return new CartClient() {
            @Override
            public ApiResponse<Map<String, Object>> validateCoupon(Map<String, Object> body) {
                log.warn("Cart-service unavailable for coupon validation: {}", cause.getMessage());
                return ApiResponse.error("Cart service unavailable");
            }

            @Override
            public ApiResponse<Void> useCoupon(String code) {
                log.warn("Cart-service unavailable for coupon use {}: {}", code, cause.getMessage());
                return ApiResponse.error("Cart service unavailable");
            }

            @Override
            public ApiResponse<Void> clearCart(Long userId) {
                log.warn("Cart-service unavailable for cart clear {}: {}", userId, cause.getMessage());
                return ApiResponse.error("Cart service unavailable");
            }
        };
    }
}
