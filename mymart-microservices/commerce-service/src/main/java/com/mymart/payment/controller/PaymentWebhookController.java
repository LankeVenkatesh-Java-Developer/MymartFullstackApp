package com.mymart.payment.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.payment.service.PaymentWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
@Tag(name = "Payment Webhooks", description = "Razorpay webhook receiver (signature verified, no auth)")
public class PaymentWebhookController {

    private final PaymentWebhookService webhookService;

    @PostMapping("/razorpay")
    @Operation(summary = "Razorpay webhook endpoint - verifies X-Razorpay-Signature HMAC")
    public ResponseEntity<ApiResponse<Map<String, String>>> razorpayWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {
        boolean accepted = webhookService.handleRazorpayWebhook(payload, signature, eventId);
        if (!accepted) {
            return ResponseEntity.status(401)
                    .body(ApiResponse.error("Invalid webhook signature"));
        }
        return ResponseEntity.ok(ApiResponse.success(Map.of("received", "true")));
    }
}
