package com.mymart.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlugUtilTest {

    @Test
    void toSlug_convertsToLowercaseHyphenated() {
        assertEquals("hello-world", SlugUtil.toSlug("Hello World"));
        assertEquals("iphone-15-pro", SlugUtil.toSlug("iPhone 15 Pro!"));
    }

    @Test
    void toSlug_handlesSpecialCharacters() {
        assertEquals("product-name-123", SlugUtil.toSlug("Product@Name#123"));
    }

    @Test
    void toSlug_emptyInput() {
        assertEquals("", SlugUtil.toSlug(""));
        assertEquals("", SlugUtil.toSlug(null));
    }

    @Test
    void uniqueSlug_appendsSuffix() {
        assertEquals("my-product-abc123", SlugUtil.uniqueSlug("My Product", "abc123"));
    }

    @Test
    void randomToken_isUniqueAndLongEnough() {
        String token1 = SlugUtil.randomToken();
        String token2 = SlugUtil.randomToken();
        assertNotEquals(token1, token2);
        assertTrue(token1.length() >= 32);
    }
}
