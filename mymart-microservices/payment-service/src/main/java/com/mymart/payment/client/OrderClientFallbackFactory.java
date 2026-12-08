package com.mymart.payment.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.payment.client.dto.OrderSummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class OrderClientFallbackFactory implements FallbackFactory<OrderClient> {

    @Override
    public OrderClient create(Throwable cause) {
        return new OrderClient() {
            @Override
            public ApiResponse<OrderSummary> getOrder(Long id) {
                log.warn("Order-service unavailable for order {}: {}", id, cause.getMessage());
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<OrderSummary> getOrderByNumber(String orderNumber) {
                log.warn("Order-service unavailable for order {}: {}", orderNumber, cause.getMessage());
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<Void> markOrderPaid(Long id, Map<String, String> body) {
                log.warn("Order-service unavailable for markOrderPaid {}: {}", id, cause.getMessage());
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<Void> markOrderPaymentFailed(Long id, Map<String, String> body) {
                log.warn("Order-service unavailable for markOrderPaymentFailed {}: {}", id, cause.getMessage());
                return ApiResponse.error("Order service unavailable");
            }

            @Override
            public ApiResponse<Void> markOrderRefunded(Long id) {
                log.warn("Order-service unavailable for markOrderRefunded {}: {}", id, cause.getMessage());
                return ApiResponse.error("Order service unavailable");
            }
        };
    }
}
