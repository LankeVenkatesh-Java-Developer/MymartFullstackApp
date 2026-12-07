package com.mymart.payment.gateway;

import com.mymart.common.exception.PaymentException;
import com.mymart.payment.service.PaymentGatewaySettingsService;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Razorpay payment gateway integration.
 * Credentials are resolved at runtime from the admin-managed
 * payment_gateway_settings table (with environment-variable fallback).
 * Secrets are never logged or exposed to clients.
 */
@Slf4j
@Component
public class RazorpayPaymentGateway implements PaymentGateway {

    private final PaymentGatewaySettingsService settingsService;
    private volatile RazorpayClient client;
    private volatile String clientCredentialsHash;

    public RazorpayPaymentGateway(PaymentGatewaySettingsService settingsService) {
        this.settingsService = settingsService;
    }

    private PaymentGatewaySettingsService.RazorpayConfig config() {
        return settingsService.getEffectiveConfig();
    }

    private RazorpayClient client() {
        PaymentGatewaySettingsService.RazorpayConfig cfg = config();
        if (!cfg.isConfigured()) {
            throw new PaymentException("Razorpay credentials are not configured. "
                    + "Configure them in Admin → Payment Gateway settings.");
        }
        String hash = sha256(cfg.keyId() + ":" + cfg.keySecret());
        if (client == null || !hash.equals(clientCredentialsHash)) {
            synchronized (this) {
                if (client == null || !hash.equals(clientCredentialsHash)) {
                    try {
                        client = new RazorpayClient(cfg.keyId(), cfg.keySecret());
                        clientCredentialsHash = hash;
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
    public boolean isEnabled() {
        return config().enabled();
    }

    @Override
    public String getPublicKeyId() {
        return config().keyId();
    }

    @Override
    public GatewayOrderResult createOrder(GatewayOrderRequest request) {
        PaymentGatewaySettingsService.RazorpayConfig cfg = config();
        if (!cfg.enabled()) {
            throw new PaymentException("Razorpay payment gateway is disabled");
        }
        try {
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", request.amount().movePointRight(2).longValue()); // paise
            orderRequest.put("currency", cfg.currency() != null ? cfg.currency() : request.currency());
            orderRequest.put("receipt", request.orderReference());
            orderRequest.put("payment_capture", 1);

            Order order = client().orders.create(orderRequest);
            String gatewayOrderId = order.get("id");
            log.info("Razorpay order created: {}", gatewayOrderId);
            return new GatewayOrderResult(gatewayOrderId, null, cfg.keyId(), null);
        } catch (PaymentException e) {
            throw e;
        } catch (Exception e) {
            throw new PaymentException("Failed to create Razorpay order: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyPayment(GatewayVerificationRequest request) {
        PaymentGatewaySettingsService.RazorpayConfig cfg = config();
        boolean signatureValid;
        try {
            JSONObject paymentVerification = new JSONObject();
            paymentVerification.put("razorpay_order_id", request.gatewayOrderId());
            paymentVerification.put("razorpay_payment_id", request.gatewayPaymentId());
            paymentVerification.put("razorpay_signature", request.signature());
            signatureValid = Utils.verifyPaymentSignature(paymentVerification, cfg.keySecret());
        } catch (Exception e) {
            log.warn("Razorpay signature verification failed: {}", e.getMessage());
            return false;
        }
        if (!signatureValid) {
            log.warn("Razorpay signature verification returned false for payment {}", request.gatewayPaymentId());
            return false;
        }

        // Confirm authoritative status with Razorpay before marking paid
        String status = fetchPaymentStatus(request.gatewayPaymentId());
        if (status != null && !"captured".equalsIgnoreCase(status)
                && !"authorized".equalsIgnoreCase(status)) {
            log.warn("Razorpay payment {} status is {}, not captured", request.gatewayPaymentId(), status);
            return false;
        }
        return true;
    }

    @Override
    public String fetchPaymentStatus(String gatewayPaymentId) {
        try {
            com.razorpay.Payment payment = client().payments.fetch(gatewayPaymentId);
            Object status = payment.get("status");
            return status != null ? status.toString() : null;
        } catch (Exception e) {
            log.warn("Failed to fetch Razorpay payment status for {}: {}", gatewayPaymentId, e.getMessage());
            return null;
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

    @Override
    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        String webhookSecret = config().webhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank() || signatureHeader == null) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(
                    mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signatureHeader.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.warn("Razorpay webhook signature verification error: {}", e.getMessage());
            return false;
        }
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }
}
