package com.mymart.ai.client.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Subset of commerce-service OrderResponse used by AI tools.
 * Unknown fields from the upstream payload are ignored.
 */
@Data
public class OrderSummary {
    private Long id;
    private String orderNumber;
    private Long userId;
    private List<OrderItemSummary> items;
    private BigDecimal total;
    private String status;
    private String paymentStatus;
    private String trackingNumber;
    private String estimatedDelivery;
    private LocalDateTime createdAt;

    @Data
    public static class OrderItemSummary {
        private Long productId;
        private String productName;
        private Integer quantity;
        private BigDecimal price;
    }
}
