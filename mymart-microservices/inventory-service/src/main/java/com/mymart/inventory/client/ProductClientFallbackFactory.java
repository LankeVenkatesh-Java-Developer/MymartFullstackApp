package com.mymart.inventory.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.inventory.client.dto.ProductSummary;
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
        return new ProductClient() {
            @Override
            public ApiResponse<ProductSummary> getProduct(Long id) {
                log.warn("Product-service unavailable for product {}: {}", id, cause.getMessage());
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<List<ProductSummary>> getLowStock(int threshold, Integer limit) {
                log.warn("Product-service unavailable for low-stock: {}", cause.getMessage());
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<Map<String, Object>> incrementStock(Long id, Map<String, Integer> body) {
                log.warn("Product-service unavailable for stock increment {}: {}", id, cause.getMessage());
                return ApiResponse.error("Product service unavailable");
            }

            @Override
            public ApiResponse<Map<String, Object>> decrementStock(Long id, Map<String, Integer> body) {
                log.warn("Product-service unavailable for stock decrement {}: {}", id, cause.getMessage());
                return ApiResponse.error("Product service unavailable");
            }
        };
    }
}
