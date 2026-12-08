package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

/**
 * Feign client to category-service for category name resolution.
 */
@FeignClient(name = "category-service", contextId = "adminCategoryClient",
        fallbackFactory = CategoryClientFallbackFactory.class)
public interface CategoryClient {

    @GetMapping("/internal/categories/map")
    ApiResponse<Map<Long, String>> getCategoryMap();
}
