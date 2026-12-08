package com.mymart.category.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * Feign client to product-service for product counts per category.
 * Resilience4j circuit breaker is applied via fallback.
 */
@FeignClient(name = "product-service", contextId = "categoryProductClient",
        fallbackFactory = ProductClientFallbackFactory.class)
public interface ProductClient {

    @GetMapping("/internal/products/count")
    ApiResponse<Map<String, Long>> countByCategory(@RequestParam("categoryId") Long categoryId);
}
