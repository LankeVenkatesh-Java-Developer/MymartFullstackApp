package com.mymart.ai.client;

import com.mymart.ai.client.dto.ProductSummary;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class CatalogClientFallbackFactory implements FallbackFactory<CatalogClient> {

    @Override
    public CatalogClient create(Throwable cause) {
        log.warn("CatalogClient fallback activated: {}", cause.getMessage());
        return new CatalogClient() {
            @Override
            public ApiResponse<PageResponse<ProductSummary>> searchProducts(String search, String status,
                                                                            Long categoryId, int page, int limit) {
                return ApiResponse.success(PageResponse.<ProductSummary>builder()
                        .content(List.of())
                        .page(page)
                        .limit(limit)
                        .total(0)
                        .totalPages(0)
                        .build());
            }

            @Override
            public ApiResponse<ProductSummary> getProduct(Long id) {
                return ApiResponse.error("catalog-service unavailable");
            }

            @Override
            public ApiResponse<List<ProductSummary>> getProductsByIds(List<Long> ids) {
                return ApiResponse.success(List.of());
            }

            @Override
            public ApiResponse<List<ProductSummary>> getTopProducts(int limit) {
                return ApiResponse.success(List.of());
            }

            @Override
            public ApiResponse<Map<Long, String>> getCategoryMap() {
                return ApiResponse.success(Map.of());
            }
        };
    }
}
