package com.mymart.product.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.product.client.dto.CategorySummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Feign client to category-service for category validation and name resolution.
 * Resilience4j circuit breaker is applied via fallback.
 */
@FeignClient(name = "category-service", contextId = "productCategoryClient",
        fallbackFactory = CategoryClientFallbackFactory.class)
public interface CategoryClient {

    @GetMapping("/internal/categories/{id}")
    ApiResponse<CategorySummary> getCategory(@PathVariable("id") Long id);

    @GetMapping("/internal/categories/by-ids")
    ApiResponse<List<CategorySummary>> getCategoriesByIds(@RequestParam("ids") List<Long> ids);

    @GetMapping("/internal/categories/{id}/descendants")
    ApiResponse<List<Long>> getDescendantIds(@PathVariable("id") Long id);
}
