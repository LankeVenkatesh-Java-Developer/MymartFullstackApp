package com.mymart.payment.gateway;

import com.mymart.common.exception.PaymentException;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Razorpay payment gateway integration.
 * Requires RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET environment variables.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.payment.razorpay.enabled", havingValue = "true")
public class RazorpayPaymentGateway implements PaymentGateway {

    private final String keyId;
    private final String keySecret;
    private volatile RazorpayClient client;

    public RazorpayPaymentGateway(
            @Value("${app.payment.razorpay-key-id:}") String keyId,
            @Value("${app.payment.razorpay-key-secret:}") String keySecret) {
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    private RazorpayClient client() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    if (keyId.isBlank() || keySecret.isBlank()) {
                        throw new PaymentException("Razorpay credentials are not configured");
                    }
                    try {
                        client = new RazorpayClient(keyId, keySecret);
                    } catch (Exception e) {
                        throw new PaymentException("Failed to initialize Razorpay client", e);
                    }
                }
            }
        }
        return client;
    }

    @Override
    public String getName() {
        return "RAZORPAY";
    }

    @Override
    public GatewayOrderResult createOrder(GatewayOrderRequest request) {
        try {
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", request.amount().movePointRight(2).longValue()); // paise
            orderRequest.put("currency", request.currency());
            orderRequest.put("receipt", request.orderReference());
            orderRequest.put("payment_capture", 1);

            Order order = client().orders.create(orderRequest);
            String gatewayOrderId = order.get("id");
            log.info("Razorpay order created: {}", gatewayOrderId);
            return new GatewayOrderResult(gatewayOrderId, null, keyId, null);
        } catch (Exception e) {
            throw new PaymentException("Failed to create Razorpay order: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyPayment(GatewayVerificationRequest request) {
        try {
            JSONObject paymentVerification = new JSONObject();
            paymentVerification.put("razorpay_order_id", request.gatewayOrderId());
            paymentVerification.put("razorpay_payment_id", request.gatewayPaymentId());
            paymentVerification.put("razorpay_signature", request.signature());
            Utils.verifyPaymentSignature(paymentVerification, keySecret);
            return true;
        } catch (Exception e) {
            log.warn("Razorpay signature verification failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public GatewayRefundResult refund(GatewayRefundRequest request) {
        try {
            JSONObject refundRequest = new JSONObject();
            if (request.amount() != null) {
                refundRequest.put("amount", request.amount().movePointRight(2).longValue());
            }
            if (request.reason() != null) {
                refundRequest.put("notes", new JSONObject().put("reason", request.reason()));
            }
            com.razorpay.Refund refund = client().payments.refund(
                    request.gatewayPaymentId(), refundRequest);
            return new GatewayRefundResult(refund.get("id"), refund.get("status"));
        } catch (Exception e) {
            throw new PaymentException("Razorpay refund failed: " + e.getMessage(), e);
        }
    }
}
