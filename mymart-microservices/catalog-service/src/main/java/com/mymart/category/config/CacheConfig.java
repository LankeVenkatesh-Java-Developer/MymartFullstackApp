package com.mymart.category.config;

/**
 * Cache name constants for the category module. The Redis CacheManager bean
 * is provided once by com.mymart.product.config.CacheConfig.
 */
public final class CacheConfig {

    public static final String CATEGORIES_CACHE = "categories";

    private CacheConfig() {
    }
}