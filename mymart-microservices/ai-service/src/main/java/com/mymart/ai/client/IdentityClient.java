package com.mymart.ai.client;

import com.mymart.ai.client.dto.SellerProfileSummary;
import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Calls identity-service public seller profile API with the seller's JWT
 * forwarded. Requires ROLE_SELLER — enforced downstream.
 */
@FeignClient(name = "identity-service", contextId = "aiIdentityClient",
        fallbackFactory = IdentityClientFallbackFactory.class)
public interface IdentityClient {

    @GetMapping("/api/sellers/me")
    ApiResponse<SellerProfileSummary> getMySellerProfile();
}
