package com.mymart.payment.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Minimal order view needed by payment-service (mirrors order-service OrderResponse).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSummary {
    private Long id;
    private String orderNumber;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private BigDecimal total;
    private String status;
    private String paymentStatus;
    private String paymentMethod;
    private List<OrderItemSummary> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemSummary {
        private Long id;
        private Long productId;
        private String productName;
        private String sku;
        private BigDecimal price;
        private int quantity;
        private BigDecimal total;
    }
}
