package com.mymart.email.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.email.dto.EmailSettingsRequest;
import com.mymart.email.dto.EmailSettingsResponse;
import com.mymart.email.dto.EmailTestResult;
import com.mymart.email.dto.TestEmailRequest;
import com.mymart.email.service.EmailSettingsService;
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
public class EmailController {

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
