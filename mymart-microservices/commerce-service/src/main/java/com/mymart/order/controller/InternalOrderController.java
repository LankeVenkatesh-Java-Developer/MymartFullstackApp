package com.mymart.order.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import com.mymart.order.dto.OrderResponse;
import com.mymart.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * Internal service-to-service endpoints (not routed by the API gateway).
 * Used by payment-service for payment status callbacks.
 */
@RestController
@RequestMapping("/internal/orders")
@RequiredArgsConstructor
@Tag(name = "Internal Orders", description = "Service-to-service order operations")
public class InternalOrderController {

    private final OrderService orderService;

    @GetMapping
    @Operation(summary = "Paginated order list with filters (internal, e.g. reports)")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                orderService.getAdminOrders(status, userId, search, startDate, endDate, page, limit)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID (internal)")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(orderService.toResponse(orderService.findOrder(id))));
    }

    @GetMapping("/number/{orderNumber}")
    @Operation(summary = "Get order by order number (internal)")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderByNumber(@PathVariable String orderNumber) {
        return ResponseEntity.ok(ApiResponse.success(orderService.toResponse(
                orderService.findOrderByNumber(orderNumber))));
    }

    @PostMapping("/{id}/paid")
    @Operation(summary = "Mark order as paid (internal, called by payment-service)")
    public ResponseEntity<ApiResponse<Void>> markPaid(@PathVariable Long id,
                                                      @RequestBody(required = false) java.util.Map<String, String> body) {
        String method = body != null ? body.get("paymentMethod") : null;
        orderService.markOrderPaid(id, method);
        return ResponseEntity.ok(ApiResponse.success("Order marked as paid"));
    }

    @PostMapping("/{id}/payment-failed")
    @Operation(summary = "Mark order payment as failed (internal)")
    public ResponseEntity<ApiResponse<Void>> markPaymentFailed(@PathVariable Long id,
                                                               @RequestBody(required = false) java.util.Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        orderService.markOrderPaymentFailed(id, reason);
        return ResponseEntity.ok(ApiResponse.success("Order payment marked as failed"));
    }

    @PostMapping("/{id}/refunded")
    @Operation(summary = "Mark order as refunded (internal)")
    public ResponseEntity<ApiResponse<Void>> markRefunded(@PathVariable Long id) {
        orderService.markOrderRefunded(id);
        return ResponseEntity.ok(ApiResponse.success("Order marked as refunded"));
    }

    // ------------------------------------------------------------------
    // Admin dashboard aggregates (consumed by admin-service)
    // ------------------------------------------------------------------

    @GetMapping("/stats")
    @Operation(summary = "Order dashboard stats (internal)")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> getStats() {
        return ResponseEntity.ok(ApiResponse.success(orderService.getDashboardStats()));
    }

    @GetMapping("/revenue-chart")
    @Operation(summary = "Revenue chart data (internal)")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> getRevenueChart(
            @RequestParam(defaultValue = "monthly") String period) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getRevenueChart(period)));
    }

    @GetMapping("/orders-chart")
    @Operation(summary = "Orders chart data (internal)")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> getOrdersChart(
            @RequestParam(defaultValue = "monthly") String period) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrdersChart(period)));
    }

    @GetMapping("/recent")
    @Operation(summary = "Recent orders (internal)")
    public ResponseEntity<ApiResponse<java.util.List<com.mymart.order.dto.OrderResponse>>> getRecentOrders(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getRecentOrders(limit)));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Orders for a customer (internal)")
    public ResponseEntity<ApiResponse<com.mymart.common.response.PageResponse<com.mymart.order.dto.OrderResponse>>> getCustomerOrders(
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getCustomerOrders(customerId, page, limit)));
    }
}
