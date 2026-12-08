package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class CategoryClientFallbackFactory implements FallbackFactory<CategoryClient> {

    @Override
    public CategoryClient create(Throwable cause) {
        log.warn("Category-service unavailable for admin dashboard: {}", cause.getMessage());
        return () -> ApiResponse.error("Category service unavailable");
    }
}
