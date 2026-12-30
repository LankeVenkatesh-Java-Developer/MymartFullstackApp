package com.mymart.ai.client;

import com.mymart.ai.client.dto.OrderSummary;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Calls commerce-service PUBLIC order APIs with the end user's JWT forwarded
 * (see JwtForwardingFeignInterceptor). Ownership checks are enforced by
 * commerce-service itself — the AI layer cannot read other customers' orders.
 */
@FeignClient(name = "commerce-service", contextId = "aiOrderClient",
        fallbackFactory = OrderClientFallbackFactory.class)
public interface OrderClient {

    @GetMapping("/api/orders/{id}")
    ApiResponse<OrderSummary> getOrder(@PathVariable Long id);

    @GetMapping("/api/orders")
    ApiResponse<PageResponse<OrderSummary>> getMyOrders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit);
}
