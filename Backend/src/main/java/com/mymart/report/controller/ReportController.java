package com.mymart.report.controller;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.response.ApiResponse;
import com.mymart.order.entity.Order;
import com.mymart.order.entity.OrderStatus;
import com.mymart.order.repository.OrderRepository;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.report.service.ReportService;
import com.mymart.user.entity.User;
import com.mymart.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Reports", description = "Admin Excel and JSON business reports")
public class ReportController {

    private final ReportService reportService;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @GetMapping("/products")
    @Operation(summary = "Product report (JSON)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> productReport(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        List<Product> products = productRepository.search("ACTIVE", categoryId, null, null, null,
                null, null, null, PageRequest.of(0, 10000)).getContent();
        List<Map<String, Object>> rows = products.stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("name", p.getName());
            m.put("sku", p.getSku());
            m.put("category", p.getCategory() != null ? p.getCategory().getName() : null);
            m.put("brand", p.getBrand());
            m.put("price", p.getPrice());
            m.put("stock", p.getStockQuantity());
            m.put("status", p.getStatus());
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "data", rows,
                "filename", "product_report.xlsx",
                "downloadUrl", "/api/reports/download/products")));
    }

    @GetMapping("/orders")
    @Operation(summary = "Order report (JSON)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> orderReport(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        OrderStatus statusEnum = null;
        if (status != null && !status.isBlank()) {
            try { statusEnum = OrderStatus.valueOf(status.toUpperCase()); }
            catch (IllegalArgumentException e) { throw new BadRequestException("Invalid status: " + status); }
        }
        List<Order> orders = orderRepository.searchAdmin(statusEnum, null, null, startDate, endDate,
                PageRequest.of(0, 10000)).getContent();
        List<Map<String, Object>> rows = orders.stream().map(o -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("orderNumber", o.getOrderNumber());
            m.put("customer", o.getUser() != null ? o.getUser().getFullName() : o.getFullName());
            m.put("status", o.getStatus().name());
            m.put("paymentStatus", o.getPaymentStatus().name());
            m.put("total", o.getTotal());
            m.put("createdAt", o.getCreatedAt());
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "data", rows,
                "filename", "order_report.xlsx",
                "downloadUrl", "/api/reports/download/orders")));
    }

    @GetMapping("/customers")
    @Operation(summary = "Customer report (JSON)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> customerReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        List<User> users = userRepository.findAll();
        List<Map<String, Object>> rows = users.stream()
                .filter(u -> startDate == null || (u.getCreatedAt() != null && !u.getCreatedAt().isBefore(startDate)))
                .filter(u -> endDate == null || (u.getCreatedAt() != null && !u.getCreatedAt().isAfter(endDate)))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("name", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("mobile", u.getMobile());
                    m.put("role", u.getRole().name());
                    m.put("status", u.getStatus().name());
                    m.put("createdAt", u.getCreatedAt());
                    return m;
                }).toList();
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "data", rows,
                "filename", "customer_report.xlsx",
                "downloadUrl", "/api/reports/download/customers")));
    }

    @GetMapping({"/sales", "/revenue"})
    @Operation(summary = "Sales/revenue report (JSON)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> salesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        List<Order> orders = orderRepository.searchAdmin(null, null, null, startDate, endDate,
                PageRequest.of(0, 10000)).getContent();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalOrders", orders.size());
        summary.put("totalRevenue", orders.stream()
                .filter(o -> o.getPaymentStatus() == com.mymart.order.entity.PaymentStatus.PAID)
                .map(Order::getTotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        summary.put("filename", "sales_report.xlsx");
        summary.put("downloadUrl", "/api/reports/download/sales");
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    @GetMapping("/inventory")
    @Operation(summary = "Inventory report (JSON)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> inventoryReport(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String stockStatus) {
        Boolean inStock = "in_stock".equals(stockStatus) ? Boolean.TRUE
                : "out_of_stock".equals(stockStatus) ? Boolean.FALSE : null;
        List<Product> products = productRepository.search("ACTIVE", categoryId, null, null, null,
                inStock, null, null, PageRequest.of(0, 10000)).getContent();
        List<Map<String, Object>> rows = products.stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("name", p.getName());
            m.put("sku", p.getSku());
            m.put("stock", p.getStockQuantity());
            m.put("price", p.getPrice());
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "data", rows,
                "filename", "inventory_report.xlsx",
                "downloadUrl", "/api/reports/download/inventory")));
    }

    @GetMapping("/categories")
    @Operation(summary = "Category report (JSON)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> categoryReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        List<Product> products = productRepository.search("ACTIVE", null, null, null, null,
                null, null, null, PageRequest.of(0, 10000)).getContent();
        Map<String, Long> byCategory = new LinkedHashMap<>();
        products.forEach(p -> {
            String name = p.getCategory() != null ? p.getCategory().getName() : "Uncategorized";
            byCategory.merge(name, 1L, Long::sum);
        });
        List<Map<String, Object>> rows = byCategory.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("category", e.getKey());
            m.put("productCount", e.getValue());
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "data", rows,
                "filename", "category_report.xlsx",
                "downloadUrl", "/api/reports/download/categories")));
    }

    @GetMapping("/download/{reportType}")
    @Operation(summary = "Download a report as an Excel (.xlsx) file")
    public ResponseEntity<byte[]> downloadReport(
            @PathVariable String reportType,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String stockStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) throws IOException {

        byte[] content;
        String filename;
        OrderStatus statusEnum = null;
        if (status != null && !status.isBlank()) {
            try { statusEnum = OrderStatus.valueOf(status.toUpperCase()); }
            catch (IllegalArgumentException e) { throw new BadRequestException("Invalid status: " + status); }
        }

        switch (reportType.toLowerCase()) {
            case "products" -> {
                content = reportService.generateProductReport(categoryId);
                filename = "product_report.xlsx";
            }
            case "orders" -> {
                content = reportService.generateOrderReport(statusEnum, startDate, endDate);
                filename = "order_report.xlsx";
            }
            case "customers" -> {
                content = reportService.generateCustomerReport(startDate, endDate);
                filename = "customer_report.xlsx";
            }
            case "sales", "revenue" -> {
                content = reportService.generateSalesReport(startDate, endDate);
                filename = "sales_report.xlsx";
            }
            case "inventory" -> {
                content = reportService.generateInventoryReport(categoryId, stockStatus);
                filename = "inventory_report.xlsx";
            }
            default -> throw new BadRequestException("Unknown report type: " + reportType
                    + ". Supported: products, orders, customers, sales, revenue, inventory");
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(XLSX))
                .body(content);
    }
}
