package com.mymart.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InitiatePaymentResponse {

    private Long paymentId;
    private String paymentNumber;
    private String gateway;
    private String gatewayOrderId;
    private String paymentUrl;
    private String keyId;
    private String currency;
    private String status;
    private String orderNumber;
}
