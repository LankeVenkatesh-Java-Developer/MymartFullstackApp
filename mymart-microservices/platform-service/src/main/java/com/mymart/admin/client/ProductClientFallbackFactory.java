package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class ProductClientFallbackFactory implements FallbackFactory<ProductClient> {

    @Override
    public ProductClient create(Throwable cause) {
        log.warn("Product-service unavailable for admin dashboard: {}", cause.getMessage());
        return new ProductClient() {
            @Override
            public ApiResponse<Map<String, Object>> getStats() {
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<List<Map<String, Object>>> getTopProducts(int limit) {
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<List<Map<String, Object>>> getCategoryDistribution() {
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<List<Map<String, Object>>> getLowStock(int threshold, Integer limit) {
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<com.mymart.common.response.PageResponse<Map<String, Object>>> getProducts(
                    String search, String status, Long categoryId, int page, int limit) {
                return ApiResponse.error("Product service unavailable");
            }
        };
    }
}
