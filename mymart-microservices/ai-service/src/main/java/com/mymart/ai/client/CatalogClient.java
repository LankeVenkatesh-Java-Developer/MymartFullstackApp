package com.mymart.ai.client;

import com.mymart.ai.client.dto.ProductSummary;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Feign client to catalog-service internal endpoints for product/category lookups.
 */
@FeignClient(name = "catalog-service", contextId = "aiCatalogClient",
        fallbackFactory = CatalogClientFallbackFactory.class)
public interface CatalogClient {

    @GetMapping("/internal/products")
    ApiResponse<PageResponse<ProductSummary>> searchProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int limit);

    @GetMapping("/internal/products/{id}")
    ApiResponse<ProductSummary> getProduct(@PathVariable Long id);

    @GetMapping("/internal/products/by-ids")
    ApiResponse<List<ProductSummary>> getProductsByIds(@RequestParam List<Long> ids);

    @GetMapping("/internal/products/top")
    ApiResponse<List<ProductSummary>> getTopProducts(@RequestParam(defaultValue = "8") int limit);

    @GetMapping("/internal/categories/map")
    ApiResponse<Map<Long, String>> getCategoryMap();
}
