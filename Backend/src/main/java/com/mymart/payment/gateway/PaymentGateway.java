package com.mymart.payment.gateway;

import java.math.BigDecimal;

public interface PaymentGateway {

    String getName();

    GatewayOrderResult createOrder(GatewayOrderRequest request);

    boolean verifyPayment(GatewayVerificationRequest request);

    GatewayRefundResult refund(GatewayRefundRequest request);

    /** Public key identifier safe to expose to clients (e.g. Razorpay Key ID). */
    default String getPublicKeyId() {
        return null;
    }

    /** Whether the gateway is currently enabled by admin configuration. */
    default boolean isEnabled() {
        return true;
    }

    /** Verify a webhook payload signature. Returns false by default. */
    default boolean verifyWebhookSignature(String payload, String signatureHeader) {
        return false;
    }

    /** Fetch the authoritative payment status from the gateway. */
    default String fetchPaymentStatus(String gatewayPaymentId) {
        return null;
    }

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
