package com.mymart.payment.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.payment.dto.PaymentGatewaySettingsRequest;
import com.mymart.payment.dto.PaymentGatewaySettingsResponse;
import com.mymart.payment.dto.PaymentTestResult;
import com.mymart.payment.service.PaymentGatewaySettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/payment-gateway")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Payment Gateway Settings", description = "Razorpay gateway configuration (admin only)")
public class AdminPaymentGatewayController {

    private final PaymentGatewaySettingsService settingsService;

    @GetMapping("/settings")
    @Operation(summary = "Get Razorpay configuration (secrets are never returned)")
    public ResponseEntity<ApiResponse<PaymentGatewaySettingsResponse>> getSettings() {
        return ResponseEntity.ok(ApiResponse.success(settingsService.getSettings()));
    }

    @PostMapping("/settings")
    @Operation(summary = "Create Razorpay configuration")
    public ResponseEntity<ApiResponse<PaymentGatewaySettingsResponse>> createSettings(
            @Valid @RequestBody PaymentGatewaySettingsRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Payment gateway settings saved",
                settingsService.saveSettings(request)));
    }

    @PutMapping("/settings")
    @Operation(summary = "Update Razorpay configuration")
    public ResponseEntity<ApiResponse<PaymentGatewaySettingsResponse>> updateSettings(
            @Valid @RequestBody PaymentGatewaySettingsRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Payment gateway settings updated",
                settingsService.saveSettings(request)));
    }

    @PatchMapping("/toggle")
    @Operation(summary = "Enable or disable the Razorpay gateway")
    public ResponseEntity<ApiResponse<PaymentGatewaySettingsResponse>> toggle(
            @RequestParam boolean enabled) {
        return ResponseEntity.ok(ApiResponse.success(
                "Payment gateway " + (enabled ? "enabled" : "disabled"),
                settingsService.toggle(enabled)));
    }

    @PostMapping("/test-connection")
    @Operation(summary = "Validate Razorpay credentials against the Razorpay API")
    public ResponseEntity<ApiResponse<PaymentTestResult>> testConnection() {
        return ResponseEntity.ok(ApiResponse.success(settingsService.testConnection()));
    }
}
