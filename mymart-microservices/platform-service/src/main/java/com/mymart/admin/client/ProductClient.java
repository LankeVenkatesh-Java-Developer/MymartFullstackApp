package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Feign client to product-service for admin dashboard product aggregates.
 */
@FeignClient(name = "catalog-service", contextId = "adminProductClient",
        fallbackFactory = ProductClientFallbackFactory.class)
public interface ProductClient {

    @GetMapping("/internal/products/stats")
    ApiResponse<Map<String, Object>> getStats();

    @GetMapping("/internal/products/top")
    ApiResponse<List<Map<String, Object>>> getTopProducts(@RequestParam(defaultValue = "5") int limit);

    @GetMapping("/internal/products/category-distribution")
    ApiResponse<List<Map<String, Object>>> getCategoryDistribution();

    @GetMapping("/internal/products/low-stock")
    ApiResponse<List<Map<String, Object>>> getLowStock(@RequestParam(defaultValue = "5") int threshold,
                                                       @RequestParam(required = false) Integer limit);

    @GetMapping("/internal/products")
    ApiResponse<com.mymart.common.response.PageResponse<Map<String, Object>>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int limit);
}
