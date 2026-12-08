package com.mymart.cart.controller;

import com.mymart.cart.dto.CartResponse;
import com.mymart.cart.entity.Coupon;
import com.mymart.cart.service.CartService;
import com.mymart.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Internal service-to-service endpoints (not routed by the API gateway).
 * Used by order-service for cart validation, coupon checks and cart clearing.
 */
@RestController
@RequestMapping("/internal/cart")
@RequiredArgsConstructor
@Tag(name = "Internal Cart", description = "Service-to-service cart and coupon operations")
public class InternalCartController {

    private final CartService cartService;

    @GetMapping("/{userId}")
    @Operation(summary = "Get cart with totals for a user (internal)")
    public ResponseEntity<ApiResponse<CartResponse>> getCart(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success(cartService.getCartForUser(userId)));
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "Clear cart after order placement (internal)")
    public ResponseEntity<ApiResponse<Void>> clearCart(@PathVariable Long userId) {
        cartService.clearCartForUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Cart cleared"));
    }

    @PostMapping("/coupons/validate")
    @Operation(summary = "Validate a coupon code against a subtotal (internal)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> validateCoupon(
            @RequestBody Map<String, Object> body) {
        String code = (String) body.get("code");
        BigDecimal subtotal = new BigDecimal(body.get("subtotal").toString());
        Coupon coupon = cartService.validateCouponForOrder(code, subtotal);
        if (coupon == null) {
            return ResponseEntity.ok(ApiResponse.success(Map.of("valid", false)));
        }
        BigDecimal discount = cartService.calculateDiscount(coupon, subtotal);
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "valid", true,
                "code", coupon.getCode(),
                "discount", discount)));
    }

    @PostMapping("/coupons/{code}/use")
    @Operation(summary = "Increment coupon usage after order placement (internal)")
    public ResponseEntity<ApiResponse<Void>> useCoupon(@PathVariable String code) {
        cartService.incrementCouponUsage(code);
        return ResponseEntity.ok(ApiResponse.success("Coupon usage recorded"));
    }
}
