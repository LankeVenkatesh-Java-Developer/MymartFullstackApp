package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Feign client to user-service for admin dashboard user aggregates.
 */
@FeignClient(name = "identity-service", contextId = "adminUserClient",
        fallbackFactory = AdminUserClientFallbackFactory.class)
public interface UserClient {

    @GetMapping("/internal/users/list")
    ApiResponse<PageResponse<Map<String, Object>>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit);

    @PutMapping("/internal/users/{id}/status")
    ApiResponse<Map<String, Object>> updateStatus(@PathVariable Long id, @RequestBody Map<String, Object> body);

    @GetMapping("/internal/users/recent")
    ApiResponse<List<Map<String, Object>>> getRecentUsers(@RequestParam(defaultValue = "5") int limit);

    @GetMapping("/internal/users/count")
    ApiResponse<Map<String, Object>> countByRole(@RequestParam(required = false) String role);
}
