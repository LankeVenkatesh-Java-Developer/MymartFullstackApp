package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class AdminUserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        log.warn("User-service unavailable for admin dashboard: {}", cause.getMessage());
        return new UserClient() {
            @Override
            public ApiResponse<PageResponse<Map<String, Object>>> getUsers(
                    String search, String status, String role, int page, int limit) {
                return ApiResponse.error("User service unavailable");
            }

            @Override
            public ApiResponse<Map<String, Object>> updateStatus(Long id, Map<String, Object> body) {
                return ApiResponse.error("User service unavailable");
            }

            @Override
            public ApiResponse<List<Map<String, Object>>> getRecentUsers(int limit) {
                return ApiResponse.error("User service unavailable");
            }

            @Override
            public ApiResponse<Map<String, Object>> countByRole(String role) {
                return ApiResponse.error("User service unavailable");
            }
        };
    }
}
