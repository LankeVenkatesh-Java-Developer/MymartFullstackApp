package com.mymart.payment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifyPaymentRequest {

    private Long paymentId;

    private String gatewayOrderId;

    private String gatewayPaymentId;

    @NotBlank(message = "Signature is required")
    private String signature;

    private String paymentMethod;
}
