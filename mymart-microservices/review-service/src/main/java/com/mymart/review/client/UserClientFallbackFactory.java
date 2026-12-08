package com.mymart.review.client;

import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        return ids -> {
            log.warn("User-service unavailable for user lookup: {}", cause.getMessage());
            return ApiResponse.error("User service unavailable");
        };
    }
}
