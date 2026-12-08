package com.mymart.review.client;

import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class ProductClientFallbackFactory implements FallbackFactory<ProductClient> {

    @Override
    public ProductClient create(Throwable cause) {
        return new ProductClient() {
            @Override
            public ApiResponse<Map<String, Object>> getProduct(Long id) {
                log.warn("Product-service unavailable for product {}: {}", id, cause.getMessage());
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<Map<String, Object>> updateRating(Long id, Map<String, Object> body) {
                log.warn("Product-service unavailable for rating update on {}: {}", id, cause.getMessage());
                return ApiResponse.error("Product service unavailable");
            }
        };
    }
}
