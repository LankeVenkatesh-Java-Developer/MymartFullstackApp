package com.mymart.notification.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.notification.dto.EmailSettingsRequest;
import com.mymart.notification.dto.EmailSettingsResponse;
import com.mymart.notification.dto.EmailTestResult;
import com.mymart.notification.dto.TestEmailRequest;
import com.mymart.notification.service.EmailSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/email")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Email Settings", description = "SMTP configuration and email testing (admin only)")
public class AdminEmailController {

    private final EmailSettingsService emailSettingsService;

    @GetMapping("/settings")
    @Operation(summary = "Get current email/SMTP configuration (password is masked)")
    public ResponseEntity<ApiResponse<EmailSettingsResponse>> getSettings() {
        return ResponseEntity.ok(ApiResponse.success(emailSettingsService.getSettings()));
    }

    @PutMapping("/settings")
    @Operation(summary = "Create or update SMTP configuration")
    public ResponseEntity<ApiResponse<EmailSettingsResponse>> saveSettings(
            @Valid @RequestBody EmailSettingsRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Email settings saved successfully",
                emailSettingsService.saveSettings(request)));
    }

    @PostMapping("/test-connection")
    @Operation(summary = "Test SMTP server connectivity")
    public ResponseEntity<ApiResponse<EmailTestResult>> testConnection() {
        return ResponseEntity.ok(ApiResponse.success(emailSettingsService.testConnection()));
    }

    @PostMapping("/test-email")
    @Operation(summary = "Send a test email to verify the configuration end-to-end")
    public ResponseEntity<ApiResponse<EmailTestResult>> sendTestEmail(
            @Valid @RequestBody TestEmailRequest request) {
        return ResponseEntity.ok(ApiResponse.success(emailSettingsService.sendTestEmail(request.getTo())));
    }
}
