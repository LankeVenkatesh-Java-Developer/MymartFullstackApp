package com.mymart.admin.controller;

import com.mymart.admin.service.AdminService;
import com.mymart.auth.dto.UserResponse;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import com.mymart.order.dto.OrderResponse;
import com.mymart.user.dto.UserStatusUpdateRequest;
import com.mymart.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Admin dashboard statistics and customer management")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;

    @GetMapping("/dashboard/stats")
    @Operation(summary = "Dashboard summary statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getDashboardStats()));
    }

    @GetMapping("/dashboard/revenue")
    @Operation(summary = "Revenue chart data")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRevenueChart(
            @RequestParam(defaultValue = "monthly") String period) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getRevenueChart(period)));
    }

    @GetMapping("/dashboard/orders")
    @Operation(summary = "Orders chart data")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOrdersChart(
            @RequestParam(defaultValue = "monthly") String period) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getOrdersChart(period)));
    }

    @GetMapping("/dashboard/categories")
    @Operation(summary = "Category distribution")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCategoryDistribution() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getCategoryDistribution()));
    }

    @GetMapping("/dashboard/top-products")
    @Operation(summary = "Top selling products")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTopProducts(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getTopSellingProducts(limit)));
    }

    @GetMapping("/dashboard/recent-orders")
    @Operation(summary = "Recent orders")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRecentOrders(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getRecentOrders(limit)));
    }

    @GetMapping("/dashboard/recent-customers")
    @Operation(summary = "Recent customers")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRecentCustomers(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getRecentCustomers(limit)));
    }

    @GetMapping("/dashboard/low-stock")
    @Operation(summary = "Low stock products")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLowStock() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getLowStockProducts()));
    }

    @GetMapping("/customers")
    @Operation(summary = "List customers (admin)")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> getCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getCustomers(search, status, page, limit)));
    }

    @PutMapping("/customers/{id}/status")
    @Operation(summary = "Update customer status (admin)")
    public ResponseEntity<ApiResponse<UserResponse>> updateCustomerStatus(
            @PathVariable Long id, @Valid @RequestBody UserStatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Customer status updated",
                userService.updateUserStatus(id, request)));
    }

    @GetMapping("/customers/{customerId}/orders")
    @Operation(summary = "Get orders for a specific customer (admin)")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> getCustomerOrders(
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getCustomerOrders(customerId, page, limit)));
    }
}
