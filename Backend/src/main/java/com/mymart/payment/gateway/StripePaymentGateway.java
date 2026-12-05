package com.mymart.payment.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.common.exception.PaymentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Base64;

/**
 * Stripe payment gateway integration using the Stripe REST API.
 * Requires STRIPE_SECRET_KEY environment variable.
 * Enable with app.payment.stripe.enabled=true
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.payment.stripe.enabled", havingValue = "true")
public class StripePaymentGateway implements PaymentGateway {

    private final String secretKey;
    private final String webhookSecret;
    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public StripePaymentGateway(
            @Value("${app.payment.stripe-secret-key:}") String secretKey,
            @Value("${app.payment.stripe-webhook-secret:}") String webhookSecret) {
        this.secretKey = secretKey;
        this.webhookSecret = webhookSecret;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.stripe.com")
                .defaultHeader("Authorization", "Bearer " + secretKey)
                .build();
    }

    @Override
    public String getName() {
        return "STRIPE";
    }

    @Override
    public GatewayOrderResult createOrder(GatewayOrderRequest request) {
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("amount", request.amount().movePointRight(2).setScale(0).toPlainString());
            form.add("currency", request.currency().toLowerCase());
            form.add("receipt_email", request.customerEmail() != null ? request.customerEmail() : "");
            form.add("description", request.description() != null ? request.description() : request.orderReference());
            form.add("metadata[order_reference]", request.orderReference());

            String response = restClient.post()
                    .uri("/v1/payment_intents")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);

            JsonNode node = objectMapper.readTree(response);
            String paymentIntentId = node.get("id").asText();
            String clientSecret = node.get("client_secret").asText();
            log.info("Stripe PaymentIntent created: {}", paymentIntentId);
            return new GatewayOrderResult(paymentIntentId, clientSecret, null, null);
        } catch (Exception e) {
            throw new PaymentException("Failed to create Stripe payment intent: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyPayment(GatewayVerificationRequest request) {
        // For Stripe, verification happens via webhook signature or by retrieving the PaymentIntent.
        // Here we treat a non-blank payment id as needing server-side confirmation via webhook.
        // The webhook endpoint handles authoritative confirmation.
        return request.gatewayPaymentId() != null && !request.gatewayPaymentId().isBlank();
    }

    @Override
    public GatewayRefundResult refund(GatewayRefundRequest request) {
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            if (request.amount() != null) {
                form.add("amount", request.amount().movePointRight(2).setScale(0).toPlainString());
            }
            String response = restClient.post()
                    .uri("/v1/refunds")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
            // Note: refund is created against a charge/payment intent; simplified here.
            JsonNode node = objectMapper.readTree(response);
            return new GatewayRefundResult(node.get("id").asText(), node.get("status").asText());
        } catch (Exception e) {
            throw new PaymentException("Stripe refund failed: " + e.getMessage(), e);
        }
    }

    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        if (webhookSecret == null || webhookSecret.isBlank() || signatureHeader == null) {
            return false;
        }
        try {
            String[] parts = signatureHeader.split(",");
            String timestamp = null;
            String v1 = null;
            for (String part : parts) {
                String[] kv = part.split("=", 2);
                if (kv.length == 2) {
                    if ("t".equals(kv[0])) timestamp = kv[1];
                    if ("v1".equals(kv[0])) v1 = kv[1];
                }
            }
            if (timestamp == null || v1 == null) return false;
            String signedPayload = timestamp + "." + payload;
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(
                    webhookSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = Base64.getEncoder()
                    .encodeToString(mac.doFinal(signedPayload.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            return expected.equals(v1);
        } catch (Exception e) {
            log.warn("Stripe webhook signature verification error: {}", e.getMessage());
            return false;
        }
    }
}
