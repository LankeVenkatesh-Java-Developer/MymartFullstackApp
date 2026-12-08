package com.mymart.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentStatisticsResponse {

    private long totalTransactions;
    private long successfulPayments;
    private long failedPayments;
    private long pendingPayments;
    private BigDecimal totalRevenue;
    private BigDecimal totalRefunds;
    private Map<String, Long> paymentsByStatus;
    private Map<String, BigDecimal> revenueByMethod;
}
