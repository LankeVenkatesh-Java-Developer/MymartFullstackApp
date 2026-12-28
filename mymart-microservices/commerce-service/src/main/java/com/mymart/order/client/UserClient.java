package com.mymart.order.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.order.client.dto.AddressResponse;
import com.mymart.order.client.dto.UserSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Feign client to user-service for user and address lookups.
 */
@FeignClient(name = "identity-service", contextId = "orderUserClient",
        fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {

    @GetMapping("/internal/users/{id}")
    ApiResponse<UserSummary> getUser(@PathVariable("id") Long id);

    @GetMapping("/internal/addresses/{id}")
    ApiResponse<AddressResponse> getAddress(@PathVariable("id") Long id);
}
