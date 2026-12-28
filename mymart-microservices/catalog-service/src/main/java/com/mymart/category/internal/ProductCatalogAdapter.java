package com.mymart.category.internal;

import com.mymart.category.repository.CategoryRepository;
import com.mymart.common.response.ApiResponse;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * In-process replacement for the former Feign ProductClient. Both modules now
 * live in catalog-service, so category statistics are read directly from the
 * products table (same database) instead of an HTTP hop.
 */
@Component
@RequiredArgsConstructor
public class ProductCatalogAdapter {

    private final ProductRepository productRepository;

    public ApiResponse<Map<String, Long>> countByCategory(Long categoryId) {
        return ApiResponse.success(Map.of("count", productRepository.countByCategoryId(categoryId)));
    }

    public ApiResponse<List<Map<String, Object>>> getCategoryDistribution() {
        List<Map<String, Object>> data = productRepository.countByCategoryIdGrouped().stream()
                .map(row -> Map.<String, Object>of(
                        "categoryId", row[0],
                        "count", ((Number) row[1]).longValue()))
                .toList();
        return ApiResponse.success(data);
    }
}
