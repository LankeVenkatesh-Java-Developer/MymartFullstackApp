package com.mymart.cart.client;

import com.mymart.cart.client.dto.ProductSummary;
import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Feign client to product-service for product details needed by cart/wishlist.
 */
@FeignClient(name = "product-service", contextId = "cartProductClient",
        fallbackFactory = ProductClientFallbackFactory.class)
public interface ProductClient {

    @GetMapping("/internal/products/{id}")
    ApiResponse<ProductSummary> getProduct(@PathVariable("id") Long id);

    @GetMapping("/internal/products/by-ids")
    ApiResponse<List<ProductSummary>> getProductsByIds(@RequestParam("ids") List<Long> ids);
}
