package com.mymart.ai.client;

import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class AdminClientFallbackFactory implements FallbackFactory<AdminClient> {

    @Override
    public AdminClient create(Throwable cause) {
        log.warn("AdminClient fallback activated: {}", cause.getMessage());
        return new AdminClient() {
            @Override
            public ApiResponse<Map<String, Object>> getDashboardStats() {
                return ApiResponse.error("Admin service unavailable. Please try again later.");
            }

            @Override
            public ApiResponse<Map<String, Object>> getTopProducts(int limit) {
                return ApiResponse.error("Admin service unavailable. Please try again later.");
            }
        };
    }
}
