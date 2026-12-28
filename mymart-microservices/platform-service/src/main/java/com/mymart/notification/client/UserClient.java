package com.mymart.notification.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

/**
 * Feign client to user-service for admin recipient lookups (new-order alerts).
 */
@FeignClient(name = "identity-service", contextId = "notificationUserClient",
        fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {

    @GetMapping("/internal/users/admins")
    ApiResponse<List<Map<String, Object>>> getAdmins();
}
