package com.mymart.payment.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import com.mymart.payment.dto.PaymentResponse;
import com.mymart.payment.dto.PaymentStatisticsResponse;
import com.mymart.payment.dto.RefundRequest;
import com.mymart.payment.service.AdminPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Payments", description = "Payment transaction management, statistics and refunds (admin only)")
public class AdminPaymentController {

    private final AdminPaymentService adminPaymentService;

    @GetMapping
    @Operation(summary = "List payment transactions with filters")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> getPayments(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(adminPaymentService.getPayments(
                status, method, customerId, orderId, search, startDate, endDate, page, limit)));
    }

    @GetMapping("/statistics")
    @Operation(summary = "Payment KPIs: totals, revenue, refunds, status breakdown")
    public ResponseEntity<ApiResponse<PaymentStatisticsResponse>> getStatistics() {
        return ResponseEntity.ok(ApiResponse.success(adminPaymentService.getStatistics()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment transaction details")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(adminPaymentService.getPayment(id)));
    }

    @PostMapping("/{id}/refund")
    @Operation(summary = "Initiate a full or partial refund for a payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> refund(
            @PathVariable Long id, @Valid @RequestBody RefundRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Refund initiated",
                adminPaymentService.refund(id, request)));
    }
}
