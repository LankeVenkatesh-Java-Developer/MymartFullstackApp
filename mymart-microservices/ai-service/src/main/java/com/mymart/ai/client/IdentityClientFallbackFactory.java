package com.mymart.ai.client;

import com.mymart.ai.client.dto.SellerProfileSummary;
import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class IdentityClientFallbackFactory implements FallbackFactory<IdentityClient> {

    @Override
    public IdentityClient create(Throwable cause) {
        log.warn("IdentityClient fallback activated: {}", cause.getMessage());
        return () -> ApiResponse.error("Identity service unavailable. Please try again later.");
    }
}
