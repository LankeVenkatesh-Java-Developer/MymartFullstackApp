package com.mymart.cart.client;

import com.mymart.cart.client.dto.ProductSummary;
import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class ProductClientFallbackFactory implements FallbackFactory<ProductClient> {

    @Override
    public ProductClient create(Throwable cause) {
        return new ProductClient() {
            @Override
            public ApiResponse<ProductSummary> getProduct(Long id) {
                log.warn("Product-service unavailable for product {}: {}", id, cause.getMessage());
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<List<ProductSummary>> getProductsByIds(List<Long> ids) {
                log.warn("Product-service unavailable for products {}: {}", ids, cause.getMessage());
                return ApiResponse.success(Collections.emptyList());
            }
        };
    }
}
