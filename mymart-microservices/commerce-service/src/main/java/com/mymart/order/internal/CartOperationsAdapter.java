package com.mymart.order.internal;

import com.mymart.cart.entity.Coupon;
import com.mymart.cart.service.CartService;
import com.mymart.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * In-process replacement for the former Feign CartClient. Cart and coupon
 * operations now execute directly inside commerce-service.
 */
@Component
@RequiredArgsConstructor
public class CartOperationsAdapter {

    private final CartService cartService;

    public ApiResponse<Map<String, Object>> validateCoupon(Map<String, Object> body) {
        String code = (String) body.get("code");
        BigDecimal subtotal = new BigDecimal(body.get("subtotal").toString());
        Coupon coupon = cartService.validateCouponForOrder(code, subtotal);
        if (coupon == null) {
            return ApiResponse.success(Map.of("valid", false));
        }
        BigDecimal discount = cartService.calculateDiscount(coupon, subtotal);
        return ApiResponse.success(Map.of(
                "valid", true,
                "code", coupon.getCode(),
                "discount", discount));
    }

    public ApiResponse<Void> useCoupon(String code) {
        cartService.incrementCouponUsage(code);
        return ApiResponse.success("Coupon usage recorded");
    }

    public ApiResponse<Void> clearCart(Long userId) {
        cartService.clearCartForUser(userId);
        return ApiResponse.success("Cart cleared");
    }
}
