package com.mymart.cart.service;

import com.mymart.cart.entity.Coupon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CartServiceTest {

    private CartService cartService;

    @BeforeEach
    void setUp() {
        // calculateDiscount does not touch repositories
        cartService = new CartService(null, null, null, null);
    }

    private Coupon coupon(String type, String value, String maxDiscount) {
        return Coupon.builder()
                .code("TEST10")
                .discountType(type)
                .discountValue(new BigDecimal(value))
                .maxDiscount(maxDiscount != null ? new BigDecimal(maxDiscount) : null)
                .minOrderAmount(BigDecimal.ZERO)
                .build();
    }

    @Test
    void percentageDiscount_calculatesCorrectly() {
        BigDecimal discount = cartService.calculateDiscount(coupon("PERCENTAGE", "10", null),
                new BigDecimal("1000.00"));
        assertEquals(new BigDecimal("100.00"), discount);
    }

    @Test
    void flatDiscount_calculatesCorrectly() {
        BigDecimal discount = cartService.calculateDiscount(coupon("FLAT", "150", null),
                new BigDecimal("1000.00"));
        assertEquals(new BigDecimal("150"), discount);
    }

    @Test
    void maxDiscount_capsPercentage() {
        BigDecimal discount = cartService.calculateDiscount(coupon("PERCENTAGE", "50", "200"),
                new BigDecimal("1000.00"));
        assertEquals(new BigDecimal("200"), discount);
    }

    @Test
    void discountNeverExceedsSubtotal() {
        BigDecimal discount = cartService.calculateDiscount(coupon("FLAT", "5000", null),
                new BigDecimal("100.00"));
        assertEquals(new BigDecimal("100.00"), discount);
    }

    @Test
    void nullCoupon_returnsZero() {
        assertEquals(BigDecimal.ZERO, cartService.calculateDiscount(null, new BigDecimal("500")));
    }
}
