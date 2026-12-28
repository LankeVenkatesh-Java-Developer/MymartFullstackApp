package com.mymart.payment.internal;

import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import com.mymart.order.dto.OrderItemResponse;
import com.mymart.order.dto.OrderResponse;
import com.mymart.order.service.OrderService;
import com.mymart.payment.client.dto.OrderSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * In-process replacement for the former Feign OrderClient. Order lookups now
 * read directly from the orders tables inside commerce-service.
 */
@Component
@RequiredArgsConstructor
public class OrderLookupAdapter {

    private final OrderService orderService;

    public ApiResponse<OrderSummary> getOrder(Long id) {
        OrderResponse order = orderService.toResponse(orderService.findOrder(id));
        return ApiResponse.success(toSummary(order));
    }

    public ApiResponse<OrderSummary> getOrderByNumber(String orderNumber) {
        OrderResponse order = orderService.toResponse(orderService.findOrderByNumber(orderNumber));
        return ApiResponse.success(toSummary(order));
    }

    private OrderSummary toSummary(OrderResponse o) {
        List<OrderSummary.OrderItemSummary> items = o.getItems() == null ? List.of()
                : o.getItems().stream()
                        .map(i -> OrderSummary.OrderItemSummary.builder()
                                .id(i.getId())
                                .productId(i.getProductId())
                                .productName(i.getProductName())
                                .sku(i.getSku())
                                .price(i.getPrice())
                                .quantity(i.getQuantity())
                                .total(i.getTotal())
                                .build())
                        .toList();
        return OrderSummary.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .userId(o.getUserId())
                .customerName(o.getCustomerName())
                .customerEmail(o.getCustomerEmail())
                .total(o.getTotal())
                .status(o.getStatus())
                .paymentStatus(o.getPaymentStatus())
                .paymentMethod(o.getPaymentMethod())
                .items(items)
                .build();
    }
}
