package com.mymart.inventory.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.inventory.client.dto.ProductSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Feign client to product-service for stock lookups, adjustments and low-stock reports.
 */
@FeignClient(name = "product-service", contextId = "inventoryProductClient",
        fallbackFactory = ProductClientFallbackFactory.class)
public interface ProductClient {

    @GetMapping("/internal/products/{id}")
    ApiResponse<ProductSummary> getProduct(@PathVariable("id") Long id);

    @GetMapping("/internal/products/low-stock")
    ApiResponse<List<ProductSummary>> getLowStock(@RequestParam("threshold") int threshold,
                                                  @RequestParam(value = "limit", required = false) Integer limit);

    @PostMapping("/internal/products/{id}/stock/increment")
    ApiResponse<Map<String, Object>> incrementStock(@PathVariable("id") Long id,
                                                    @RequestBody Map<String, Integer> body);

    @PostMapping("/internal/products/{id}/stock/decrement")
    ApiResponse<Map<String, Object>> decrementStock(@PathVariable("id") Long id,
                                                    @RequestBody Map<String, Integer> body);
}
