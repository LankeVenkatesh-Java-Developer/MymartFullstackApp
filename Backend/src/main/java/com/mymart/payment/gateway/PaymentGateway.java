package com.mymart.payment.gateway;

import java.math.BigDecimal;

public interface PaymentGateway {

    String getName();

    GatewayOrderResult createOrder(GatewayOrderRequest request);

    boolean verifyPayment(GatewayVerificationRequest request);

    GatewayRefundResult refund(GatewayRefundRequest request);

    record GatewayOrderRequest(String orderReference, BigDecimal amount, String currency,
                               String customerEmail, String customerName, String description) {
    }

    record GatewayOrderResult(String gatewayOrderId, String paymentUrl, String keyId, String secretHint) {
    }

    record GatewayVerificationRequest(String gatewayOrderId, String gatewayPaymentId,
                                      String signature, String paymentMethod) {
    }

    record GatewayRefundRequest(String gatewayPaymentId, BigDecimal amount, String reason) {
    }

    record GatewayRefundResult(String refundId, String status) {
    }
}
