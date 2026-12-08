package com.mymart.product.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.product.client.dto.CategorySummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class CategoryClientFallbackFactory implements FallbackFactory<CategoryClient> {

    @Override
    public CategoryClient create(Throwable cause) {
        return new CategoryClient() {
            @Override
            public ApiResponse<CategorySummary> getCategory(Long id) {
                log.warn("Category-service unavailable for category {}: {}", id, cause.getMessage());
                return ApiResponse.error("Category service unavailable");
            }

            @Override
            public ApiResponse<List<CategorySummary>> getCategoriesByIds(List<Long> ids) {
                log.warn("Category-service unavailable for categories {}: {}", ids, cause.getMessage());
                return ApiResponse.success(Collections.emptyList());
            }

            @Override
            public ApiResponse<List<Long>> getDescendantIds(Long id) {
                log.warn("Category-service unavailable for descendants of {}: {}", id, cause.getMessage());
                return ApiResponse.success(Collections.singletonList(id));
            }
        };
    }
}
