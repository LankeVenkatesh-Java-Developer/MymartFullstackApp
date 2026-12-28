package com.mymart.order.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.order.client.dto.AddressResponse;
import com.mymart.order.client.dto.UserSummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        return new UserClient() {
            @Override
            public ApiResponse<UserSummary> getUser(Long id) {
                log.warn("User-service unavailable for user {}: {}", id, cause.getMessage());
                return ApiResponse.error("User service unavailable");
            }

            @Override
            public ApiResponse<AddressResponse> getAddress(Long id) {
                log.warn("User-service unavailable for address {}: {}", id, cause.getMessage());
                return ApiResponse.error("User service unavailable");
            }
        };
    }
}
