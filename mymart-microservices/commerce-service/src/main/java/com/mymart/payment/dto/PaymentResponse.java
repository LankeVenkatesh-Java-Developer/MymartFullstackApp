package com.mymart.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private Long id;
    private String paymentNumber;
    private Long orderId;
    private String orderNumber;
    private String gateway;
    private String gatewayOrderId;
    private String gatewayPaymentId;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String method;
    private boolean signatureVerified;
    private String customerName;
    private BigDecimal refundAmount;
    private String refundId;
    private String failureReason;
    private LocalDateTime createdAt;
}
