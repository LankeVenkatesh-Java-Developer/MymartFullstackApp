package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Feign client to order-service for admin dashboard order aggregates.
 */
@FeignClient(name = "commerce-service", contextId = "adminOrderClient",
        fallbackFactory = OrderClientFallbackFactory.class)
public interface OrderClient {

    @GetMapping("/internal/orders/stats")
    ApiResponse<Map<String, Object>> getStats();

    @GetMapping("/internal/orders/revenue-chart")
    ApiResponse<Map<String, Object>> getRevenueChart(@RequestParam(defaultValue = "monthly") String period);

    @GetMapping("/internal/orders/orders-chart")
    ApiResponse<Map<String, Object>> getOrdersChart(@RequestParam(defaultValue = "monthly") String period);

    @GetMapping("/internal/orders/recent")
    ApiResponse<List<Map<String, Object>>> getRecentOrders(@RequestParam(defaultValue = "5") int limit);

    @GetMapping("/internal/orders/customer/{customerId}")
    ApiResponse<PageResponse<Map<String, Object>>> getCustomerOrders(
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit);

    @GetMapping("/internal/orders")
    ApiResponse<PageResponse<Map<String, Object>>> getOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int limit);
}
