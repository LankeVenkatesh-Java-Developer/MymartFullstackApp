package com.mymart.admin.service;

import com.mymart.admin.client.CategoryClient;
import com.mymart.admin.client.OrderClient;
import com.mymart.admin.client.ProductClient;
import com.mymart.admin.client.UserClient;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Generates Excel (.xlsx) business reports by aggregating data from the
 * product, order, user and category services via Feign.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final ProductClient productClient;
    private final OrderClient orderClient;
    private final UserClient userClient;
    private final CategoryClient categoryClient;

    private static final int PAGE_SIZE = 500;
    private static final int MAX_PAGES = 20; // hard cap: 10,000 rows per report

    public byte[] generateReport(String reportType, String startDate, String endDate) {
        String type = reportType == null ? "" : reportType.toLowerCase();
        return switch (type) {
            case "products" -> productsReport();
            case "categories" -> categoriesReport();
            case "customers" -> customersReport();
            case "orders" -> ordersReport(startDate, endDate);
            case "sales", "revenue" -> salesReport();
            case "inventory" -> inventoryReport();
            default -> throw new BadRequestException("Unknown report type: " + reportType);
        };
    }

    // ------------------------------------------------------------------
    // Report builders
    // ------------------------------------------------------------------

    private byte[] productsReport() {
        List<String> headers = List.of("ID", "Name", "SKU", "Category ID", "Brand",
                "Price", "Original Price", "Stock", "Status");
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> p : fetchAllProducts(null, null)) {
            rows.add(List.of(
                    p.get("id"), p.get("name"), p.get("sku"), p.get("categoryId"), p.get("brand"),
                    p.get("price"), p.get("originalPrice"), p.get("stockQuantity"), p.get("status")));
        }
        return buildWorkbook("Products", headers, rows);
    }

    private byte[] categoriesReport() {
        Map<Long, String> names = categoryNames();
        List<String> headers = List.of("Category ID", "Category Name", "Active Products");
        List<List<Object>> rows = new ArrayList<>();
        ApiResponse<List<Map<String, Object>>> dist = productClient.getCategoryDistribution();
        if (dist != null && dist.isSuccess() && dist.getData() != null) {
            for (Map<String, Object> row : dist.getData()) {
                Long categoryId = toLong(row.get("categoryId"));
                rows.add(List.of(categoryId,
                        names.getOrDefault(categoryId, "Unknown"), row.get("count")));
            }
        }
        return buildWorkbook("Categories", headers, rows);
    }

    private byte[] customersReport() {
        List<String> headers = List.of("ID", "Full Name", "Email", "Mobile", "Role",
                "Status", "Email Verified", "Registered At");
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> u : fetchAllUsers("CUSTOMER")) {
            rows.add(List.of(
                    u.get("id"), u.get("fullName"), u.get("email"), u.get("mobile"),
                    u.get("role"), u.get("status"), u.get("emailVerified"), u.get("createdAt")));
        }
        return buildWorkbook("Customers", headers, rows);
    }

    private byte[] ordersReport(String startDate, String endDate) {
        List<String> headers = List.of("Order Number", "Customer", "Email", "Items",
                "Subtotal", "Discount", "Shipping", "Tax", "Total",
                "Status", "Payment Status", "Payment Method", "Created At");
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> o : fetchAllOrders(null, null, startDate, endDate)) {
            Object items = o.get("items");
            int itemCount = items instanceof List<?> list
                    ? list.stream().mapToInt(i -> {
                        if (i instanceof Map<?, ?> m) {
                            Object q = m.get("quantity");
                            return q instanceof Number n ? n.intValue() : 1;
                        }
                        return 1;
                    }).sum()
                    : 0;
            rows.add(List.of(
                    o.get("orderNumber"), o.get("customerName"), o.get("customerEmail"), itemCount,
                    o.get("subtotal"), o.get("discount"), o.get("shipping"), o.get("tax"), o.get("total"),
                    o.get("status"), o.get("paymentStatus"), o.get("paymentMethod"), o.get("createdAt")));
        }
        return buildWorkbook("Orders", headers, rows);
    }

    private byte[] salesReport() {
        List<String> headers = List.of("Metric", "Value");
        List<List<Object>> rows = new ArrayList<>();
        ApiResponse<Map<String, Object>> stats = orderClient.getStats();
        if (stats != null && stats.isSuccess() && stats.getData() != null) {
            Map<String, Object> data = stats.getData();
            rows.add(List.of("Total Revenue (paid orders)", data.get("totalRevenue")));
            rows.add(List.of("Total Orders", data.get("totalOrders")));
            rows.add(List.of("Pending Orders", data.get("pendingOrders")));
        }
        ApiResponse<Map<String, Object>> chart = orderClient.getRevenueChart("monthly");
        if (chart != null && chart.isSuccess() && chart.getData() != null) {
            Object data = chart.getData().get("data");
            if (data instanceof List<?> list) {
                for (Object point : list) {
                    if (point instanceof Map<?, ?> m) {
                        rows.add(List.of("Revenue - " + m.get("period"), m.get("revenue")));
                    }
                }
            }
        }
        return buildWorkbook("Sales", headers, rows);
    }

    private byte[] inventoryReport() {
        List<String> headers = List.of("Product ID", "Name", "SKU", "Stock", "Status");
        List<List<Object>> rows = new ArrayList<>();
        ApiResponse<List<Map<String, Object>>> lowStock = productClient.getLowStock(5, 100);
        if (lowStock != null && lowStock.isSuccess() && lowStock.getData() != null) {
            for (Map<String, Object> p : lowStock.getData()) {
                rows.add(List.of(p.get("id"), p.get("name"), p.get("sku"),
                        p.get("stockQuantity"), p.get("status")));
            }
        }
        return buildWorkbook("Inventory (Low Stock)", headers, rows);
    }

    // ------------------------------------------------------------------
    // Data fetching (paginated, capped)
    // ------------------------------------------------------------------

    private List<Map<String, Object>> fetchAllProducts(String search, String status) {
        List<Map<String, Object>> all = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            ApiResponse<PageResponse<Map<String, Object>>> res =
                    productClient.getProducts(search, status, null, page, PAGE_SIZE);
            PageResponse<Map<String, Object>> data = res != null && res.isSuccess() ? res.getData() : null;
            if (data == null || data.getContent() == null || data.getContent().isEmpty()) break;
            all.addAll(data.getContent());
            if (page >= data.getTotalPages()) break;
        }
        return all;
    }

    private List<Map<String, Object>> fetchAllOrders(String status, Long userId,
                                                     String startDate, String endDate) {
        List<Map<String, Object>> all = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            ApiResponse<PageResponse<Map<String, Object>>> res =
                    orderClient.getOrders(status, userId, null, startDate, endDate, page, PAGE_SIZE);
            PageResponse<Map<String, Object>> data = res != null && res.isSuccess() ? res.getData() : null;
            if (data == null || data.getContent() == null || data.getContent().isEmpty()) break;
            all.addAll(data.getContent());
            if (page >= data.getTotalPages()) break;
        }
        return all;
    }

    private List<Map<String, Object>> fetchAllUsers(String role) {
        List<Map<String, Object>> all = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            ApiResponse<PageResponse<Map<String, Object>>> res =
                    userClient.getUsers(null, null, role, page, PAGE_SIZE);
            PageResponse<Map<String, Object>> data = res != null && res.isSuccess() ? res.getData() : null;
            if (data == null || data.getContent() == null || data.getContent().isEmpty()) break;
            all.addAll(data.getContent());
            if (page >= data.getTotalPages()) break;
        }
        return all;
    }

    private Map<Long, String> categoryNames() {
        ApiResponse<Map<Long, String>> res = categoryClient.getCategoryMap();
        return res != null && res.isSuccess() && res.getData() != null ? res.getData() : Map.of();
    }

    // ------------------------------------------------------------------
    // Excel helpers
    // ------------------------------------------------------------------

    private byte[] buildWorkbook(String sheetName, List<String> headers, List<List<Object>> rows) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSSFSheet sheet = workbook.createSheet(sheetName);
            Row headerRow = sheet.createRow(0);
            var headerStyle = workbook.createCellStyle();
            var font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            for (int i = 0; i < headers.size(); i++) {
                var cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
            }
            int r = 1;
            for (List<Object> rowData : rows) {
                Row row = sheet.createRow(r++);
                for (int i = 0; i < rowData.size(); i++) {
                    setCellValue(row.createCell(i), rowData.get(i));
                }
            }
            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate {} report", sheetName, e);
            throw new BadRequestException("Failed to generate report");
        }
    }

    private void setCellValue(org.apache.poi.ss.usermodel.Cell cell, Object value) {
        if (value == null) {
            cell.setCellValue("");
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else {
            cell.setCellValue(String.valueOf(value));
        }
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
