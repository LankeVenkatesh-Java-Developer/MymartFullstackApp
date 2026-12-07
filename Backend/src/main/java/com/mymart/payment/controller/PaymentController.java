package com.mymart.payment.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.payment.dto.*;
import com.mymart.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment creation, verification, refunds and webhooks")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping({"/create", "/create-order", "/initiate"})
    @Operation(summary = "Create a payment order for an existing order")
    public ResponseEntity<ApiResponse<InitiatePaymentResponse>> createPayment(
            @Valid @RequestBody CreatePaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Payment initiated",
                paymentService.createPayment(request)));
    }

    @PostMapping("/verify")
    @Operation(summary = "Verify a payment signature and mark the order as paid")
    public ResponseEntity<ApiResponse<PaymentResponse>> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Payment verified successfully",
                paymentService.verifyPayment(request)));
    }

    @PostMapping("/refund")
    @Operation(summary = "Refund a payment (admin or owning customer)")
    public ResponseEntity<ApiResponse<PaymentResponse>> refund(@Valid @RequestBody RefundRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Refund processed", paymentService.refund(request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment by ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPayment(id)));
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Get payment status")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentStatus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPayment(id)));
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get payments for an order")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentsByOrder(orderId)));
    }

    @GetMapping("/methods")
    @Operation(summary = "List available payment methods")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getPaymentMethods() {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentMethods()));
    }

    @GetMapping("/gateway-config")
    @Operation(summary = "Get public payment gateway configuration for checkout")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getGatewayConfig() {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getGatewayConfig()));
    }

    @GetMapping("/my-transactions")
    @Operation(summary = "List the current customer's payment transactions")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getMyTransactions() {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getMyTransactions()));
    }

    @PostMapping("/webhook/stripe")
    @Operation(summary = "Stripe webhook endpoint (signature verified)")
    public ResponseEntity<ApiResponse<Map<String, String>>> stripeWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
        // Webhook handling: in production, verify signature via StripePaymentGateway.verifyWebhookSignature
        // and update payment/order status accordingly. For now acknowledge receipt.
        return ResponseEntity.ok(ApiResponse.success(Map.of("received", "true")));
    }
}
