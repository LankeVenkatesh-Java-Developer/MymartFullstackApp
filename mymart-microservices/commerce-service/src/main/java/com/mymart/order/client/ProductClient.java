package com.mymart.order.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.order.client.dto.ProductSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Feign client to product-service for order-time product lookups and stock ops.
 */
@FeignClient(name = "catalog-service", contextId = "orderProductClient",
        fallbackFactory = OrderProductClientFallbackFactory.class)
public interface ProductClient {

    @GetMapping("/internal/products/by-ids")
    ApiResponse<List<ProductSummary>> getProductsByIds(@RequestParam("ids") List<Long> ids);

    @PostMapping("/internal/products/{id}/stock/decrement")
    ApiResponse<Map<String, Object>> decrementStock(@PathVariable("id") Long id,
                                                    @RequestBody Map<String, Integer> body);

    @PostMapping("/internal/products/{id}/stock/increment")
    ApiResponse<Map<String, Object>> incrementStock(@PathVariable("id") Long id,
                                                    @RequestBody Map<String, Integer> body);
}
