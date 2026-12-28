package com.mymart.admin.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class OrderClientFallbackFactory implements FallbackFactory<OrderClient> {

    @Override
    public OrderClient create(Throwable cause) {
        log.warn("Order-service unavailable for admin dashboard: {}", cause.getMessage());
        return new OrderClient() {
            @Override
            public ApiResponse<Map<String, Object>> getStats() {
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<Map<String, Object>> getRevenueChart(String period) {
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<Map<String, Object>> getOrdersChart(String period) {
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<List<Map<String, Object>>> getRecentOrders(int limit) {
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<com.mymart.common.response.PageResponse<Map<String, Object>>> getCustomerOrders(
                    Long customerId, int page, int limit) {
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<PageResponse<Map<String, Object>>> getOrders(
                    String status, Long userId, String search, String startDate, String endDate,
                    int page, int limit) {
                return ApiResponse.error("Order service unavailable");
            }
        };
    }
}
