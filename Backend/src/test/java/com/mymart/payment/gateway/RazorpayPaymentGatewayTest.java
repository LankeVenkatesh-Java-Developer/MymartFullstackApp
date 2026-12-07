package com.mymart.payment.gateway;

import com.mymart.payment.service.PaymentGatewaySettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class RazorpayPaymentGatewayTest {

    private PaymentGatewaySettingsService settingsService;
    private RazorpayPaymentGateway gateway;

    private PaymentGatewaySettingsService.RazorpayConfig config(
            String keyId, String keySecret, String webhookSecret, boolean enabled) {
        return new PaymentGatewaySettingsService.RazorpayConfig(
                keyId, keySecret, webhookSecret, enabled, "TEST", "INR",
                true, true, true, true, false,
                new BigDecimal("1"), new BigDecimal("100000"), "Test payment");
    }

    @BeforeEach
    void setUp() {
        settingsService = Mockito.mock(PaymentGatewaySettingsService.class);
        gateway = new RazorpayPaymentGateway(settingsService);
    }

    @Test
    void isEnabled_reflectsSettings() {
        when(settingsService.getEffectiveConfig()).thenReturn(config("rk_test_1", "sec", "whsec", true));
        assertTrue(gateway.isEnabled());
        when(settingsService.getEffectiveConfig()).thenReturn(config("rk_test_1", "sec", "whsec", false));
        assertFalse(gateway.isEnabled());
    }

    @Test
    void getPublicKeyId_returnsKeyId() {
        when(settingsService.getEffectiveConfig()).thenReturn(config("rzp_test_abc", "sec", "whsec", true));
        assertEquals("rzp_test_abc", gateway.getPublicKeyId());
    }

    @Test
    void createOrder_disabled_throws() {
        when(settingsService.getEffectiveConfig()).thenReturn(config("rk", "sec", "whsec", false));
        assertThrows(com.mymart.common.exception.PaymentException.class,
                () -> gateway.createOrder(new PaymentGateway.GatewayOrderRequest(
                        "ORD-1", new BigDecimal("100"), "INR", "a@b.com", "User", "desc")));
    }

    @Test
    void verifyWebhookSignature_validSignature() throws Exception {
        String secret = "webhook-secret";
        when(settingsService.getEffectiveConfig()).thenReturn(config("rk", "sec", secret, true));
        String payload = "{\"event\":\"payment.captured\"}";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        assertTrue(gateway.verifyWebhookSignature(payload, signature));
    }

    @Test
    void verifyWebhookSignature_invalidSignature() {
        when(settingsService.getEffectiveConfig()).thenReturn(config("rk", "sec", "webhook-secret", true));
        assertFalse(gateway.verifyWebhookSignature("{\"event\":\"x\"}", "bad-signature"));
    }

    @Test
    void verifyWebhookSignature_missingSecret_returnsFalse() {
        when(settingsService.getEffectiveConfig()).thenReturn(config("rk", "sec", null, true));
        assertFalse(gateway.verifyWebhookSignature("{}", "any"));
    }

    @Test
    void verifyPayment_invalidSignature_returnsFalse() {
        when(settingsService.getEffectiveConfig()).thenReturn(config("rk_test", "secret", "whsec", true));
        boolean result = gateway.verifyPayment(new PaymentGateway.GatewayVerificationRequest(
                "order_123", "pay_123", "invalid_signature", "UPI"));
        assertFalse(result);
    }
}
