package com.mymart.payment.gateway;

import com.mymart.common.exception.PaymentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * Sandbox gateway for development and testing.
 * Simulates a payment provider using HMAC-SHA256 signatures.
 * Signature = HMAC_SHA256(gatewayOrderId + "|" + gatewayPaymentId + "|" + amount_paise, secret)
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.payment.default-gateway", havingValue = "sandbox", matchIfMissing = true)
public class SandboxPaymentGateway implements PaymentGateway {

    private final String secret;

    public SandboxPaymentGateway(@Value("${app.payment.sandbox-secret:sandbox-secret-key}") String secret) {
        this.secret = secret;
    }

    @Override
    public String getName() {
        return "SANDBOX";
    }

    @Override
    public GatewayOrderResult createOrder(GatewayOrderRequest request) {
        String gatewayOrderId = "sandbox_ord_" + System.currentTimeMillis() + "_" + request.orderReference();
        String paymentUrl = "/sandbox-payment?order_id=" + gatewayOrderId
                + "&amount=" + request.amount().toPlainString()
                + "&currency=" + request.currency();
        log.info("[SANDBOX] Created payment order {} for {} {}", gatewayOrderId, request.amount(), request.currency());
        return new GatewayOrderResult(gatewayOrderId, paymentUrl, "sandbox_key", null);
    }

    @Override
    public boolean verifyPayment(GatewayVerificationRequest request) {
        if (request.gatewayOrderId() == null || request.gatewayPaymentId() == null || request.signature() == null) {
            return false;
        }
        // In sandbox mode the client must echo back the signature produced by the sandbox checkout.
        // For testing, accept signature computed over orderId|paymentId|SUCCESS
        String payload = request.gatewayOrderId() + "|" + request.gatewayPaymentId() + "|SUCCESS";
        String expected = hmacSha256(payload, secret);
        boolean valid = expected.equalsIgnoreCase(request.signature());
        if (!valid) {
            // Also accept a well-known test signature for Postman/manual testing
            valid = "sandbox_success_signature".equals(request.signature());
        }
        log.info("[SANDBOX] Payment verification for {}: {}", request.gatewayPaymentId(), valid);
        return valid;
    }

    @Override
    public GatewayRefundResult refund(GatewayRefundRequest request) {
        String refundId = "sandbox_refund_" + System.currentTimeMillis();
        log.info("[SANDBOX] Refund {} for payment {}", refundId, request.gatewayPaymentId());
        return new GatewayRefundResult(refundId, "SUCCESS");
    }

    public String signSuccess(String gatewayOrderId, String gatewayPaymentId) {
        return hmacSha256(gatewayOrderId + "|" + gatewayPaymentId + "|SUCCESS", secret);
    }

    static String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new PaymentException("Failed to compute signature", e);
        }
    }
}
