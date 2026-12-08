package com.mymart.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlugUtilTest {

    @Test
    void toSlug_normalizesSpecialCharacters() {
        assertEquals("hello-world", SlugUtil.toSlug("Hello World!"));
    }

    @Test
    void toSlug_stripsAccents() {
        assertEquals("cafe", SlugUtil.toSlug("Café"));
    }

    @Test
    void toSlug_collapsesRepeatedSeparators() {
        assertEquals("a-b-c", SlugUtil.toSlug("a---b___c"));
    }

    @Test
    void toSlug_trimsEdgeDashes() {
        assertEquals("abc", SlugUtil.toSlug("--abc--"));
    }

    @Test
    void toSlug_blankReturnsEmpty() {
        assertEquals("", SlugUtil.toSlug(null));
        assertEquals("", SlugUtil.toSlug("   "));
    }

    @Test
    void toSlug_onlySymbolsReturnsItem() {
        assertEquals("item", SlugUtil.toSlug("!!!"));
    }

    @Test
    void uniqueSlug_appendsSuffix() {
        assertEquals("my-product-abc123", SlugUtil.uniqueSlug("My Product", "abc123"));
    }

    @Test
    void randomToken_isUniqueAndHex() {
        String a = SlugUtil.randomToken();
        String b = SlugUtil.randomToken();
        assertNotEquals(a, b);
        assertEquals(32, a.length());
        assertTrue(a.matches("[0-9a-f]+"));
    }
}
