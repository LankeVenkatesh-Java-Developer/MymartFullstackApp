package com.mymart.ai.client;

import com.mymart.ai.client.dto.OrderSummary;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class OrderClientFallbackFactory implements FallbackFactory<OrderClient> {

    @Override
    public OrderClient create(Throwable cause) {
        log.warn("OrderClient fallback activated: {}", cause.getMessage());
        return new OrderClient() {
            @Override
            public ApiResponse<OrderSummary> getOrder(Long id) {
                return ApiResponse.error("Order service unavailable. Please try again later.");
            }

            @Override
            public ApiResponse<PageResponse<OrderSummary>> getMyOrders(String status, int page, int limit) {
                return ApiResponse.success(PageResponse.<OrderSummary>builder()
                        .content(List.of())
                        .page(page)
                        .limit(limit)
                        .total(0)
                        .totalPages(0)
                        .build());
            }
        };
    }
}
