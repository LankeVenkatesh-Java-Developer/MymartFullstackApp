package com.mymart.product.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductTest {

    @Test
    void discountPercent_calculatesCorrectly() {
        Product p = Product.builder()
                .price(new BigDecimal("800"))
                .originalPrice(new BigDecimal("1000"))
                .build();
        assertEquals(new BigDecimal("20"), p.getDiscountPercent());
    }

    @Test
    void discountPercent_zeroWhenNoOriginalPrice() {
        Product p = Product.builder()
                .price(new BigDecimal("800"))
                .originalPrice(null)
                .build();
        assertEquals(BigDecimal.ZERO, p.getDiscountPercent());
    }

    @Test
    void discountPercent_zeroWhenOriginalNotGreater() {
        Product p = Product.builder()
                .price(new BigDecimal("1000"))
                .originalPrice(new BigDecimal("800"))
                .build();
        assertEquals(BigDecimal.ZERO, p.getDiscountPercent());
    }

    @Test
    void isInStock_reflectsQuantity() {
        Product inStock = Product.builder().stockQuantity(5).build();
        Product outOfStock = Product.builder().stockQuantity(0).build();
        assertTrue(inStock.isInStock());
        assertFalse(outOfStock.isInStock());
    }
}
