package com.mymart.ai.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * Calls platform-service admin dashboard APIs with the admin's JWT forwarded.
 * Requires ROLE_ADMIN — enforced downstream.
 */
@FeignClient(name = "platform-service", contextId = "aiAdminClient",
        fallbackFactory = AdminClientFallbackFactory.class)
public interface AdminClient {

    @GetMapping("/api/admin/dashboard/stats")
    ApiResponse<Map<String, Object>> getDashboardStats();

    @GetMapping("/api/admin/dashboard/top-products")
    ApiResponse<Map<String, Object>> getTopProducts(@RequestParam(defaultValue = "5") int limit);
}
