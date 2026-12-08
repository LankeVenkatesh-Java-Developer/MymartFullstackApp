package com.mymart.review.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * Feign client to product-service for product existence checks and
 * rating aggregate updates.
 */
@FeignClient(name = "product-service", contextId = "reviewProductClient",
        fallbackFactory = ProductClientFallbackFactory.class)
public interface ProductClient {

    @GetMapping("/internal/products/{id}")
    ApiResponse<Map<String, Object>> getProduct(@PathVariable Long id);

    @PutMapping("/internal/products/{id}/rating")
    ApiResponse<Map<String, Object>> updateRating(@PathVariable Long id, @RequestBody Map<String, Object> body);
}
