package com.mymart.ai.context;

import com.mymart.ai.client.dto.ProductSummary;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Collects product DTOs produced by AI tools during a single chat request so the
 * controller can attach real product cards to the response. ThreadLocal because
 * chat requests are handled on virtual threads.
 */
public final class ProductCollector {

    private static final ThreadLocal<List<ProductSummary>> PRODUCTS = ThreadLocal.withInitial(ArrayList::new);

    private ProductCollector() {
    }

    public static void add(ProductSummary product) {
        if (product != null && product.getId() != null) {
            PRODUCTS.get().add(product);
        }
    }

    /** Returns deduplicated products (by id, first occurrence wins), preserving order. */
    public static List<ProductSummary> drain(int max) {
        Map<Long, ProductSummary> dedup = new LinkedHashMap<>();
        for (ProductSummary p : PRODUCTS.get()) {
            dedup.putIfAbsent(p.getId(), p);
        }
        PRODUCTS.remove();
        return dedup.values().stream().limit(max).toList();
    }

    public static void clear() {
        PRODUCTS.remove();
    }
}
