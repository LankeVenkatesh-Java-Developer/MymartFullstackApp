package com.mymart.review.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Feign client to user-service for reviewer display names.
 */
@FeignClient(name = "user-service", contextId = "reviewUserClient",
        fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {

    @GetMapping("/internal/users/by-ids")
    ApiResponse<List<Map<String, Object>>> getUsersByIds(@RequestParam List<Long> ids);
}
