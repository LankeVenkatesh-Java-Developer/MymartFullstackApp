package com.mymart.category.client;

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
            public ApiResponse<Map<String, Long>> countByCategory(Long categoryId) {
                log.warn("Product-service unavailable for category {} product count: {}", categoryId, cause.getMessage());
                return ApiResponse.success(Map.of("count", 0L));
            }
        };
    }
}
