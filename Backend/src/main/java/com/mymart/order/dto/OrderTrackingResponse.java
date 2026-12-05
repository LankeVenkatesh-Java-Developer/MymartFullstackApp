package com.mymart.order.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderTrackingResponse {

    private String orderNumber;
    private String status;
    private String paymentStatus;
    private String trackingNumber;
    private String estimatedDelivery;
    private List<StatusHistoryEntry> timeline;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusHistoryEntry {
        private String status;
        private String description;
        private String changedBy;
        private LocalDateTime timestamp;
    }
}
