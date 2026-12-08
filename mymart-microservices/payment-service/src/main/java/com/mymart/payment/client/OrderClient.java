package com.mymart.payment.client;

import com.mymart.common.response.ApiResponse;
import com.mymart.payment.client.dto.OrderSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * Feign client to order-service for order lookups and payment status callbacks.
 */
@FeignClient(name = "order-service", contextId = "paymentOrderClient",
        fallbackFactory = OrderClientFallbackFactory.class)
public interface OrderClient {

    @GetMapping("/internal/orders/{id}")
    ApiResponse<OrderSummary> getOrder(@PathVariable("id") Long id);

    @GetMapping("/internal/orders/number/{orderNumber}")
    ApiResponse<OrderSummary> getOrderByNumber(@PathVariable("orderNumber") String orderNumber);

    @PostMapping("/internal/orders/{id}/paid")
    ApiResponse<Void> markOrderPaid(@PathVariable("id") Long id, @RequestBody Map<String, String> body);

    @PostMapping("/internal/orders/{id}/payment-failed")
    ApiResponse<Void> markOrderPaymentFailed(@PathVariable("id") Long id, @RequestBody Map<String, String> body);

    @PostMapping("/internal/orders/{id}/refunded")
    ApiResponse<Void> markOrderRefunded(@PathVariable("id") Long id);
}
