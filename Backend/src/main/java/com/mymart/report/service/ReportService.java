package com.mymart.report.service;

import com.mymart.order.entity.Order;
import com.mymart.order.entity.OrderStatus;
import com.mymart.order.repository.OrderRepository;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.user.entity.User;
import com.mymart.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_ONLY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public byte[] generateProductReport(Long categoryId) throws IOException {
        List<Product> products = productRepository.search("ACTIVE", categoryId, null, null, null,
                null, null, null, PageRequest.of(0, 10000)).getContent();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Products");
            String[] headers = {"ID", "Name", "SKU", "Category", "Brand", "Price", "Original Price",
                    "Discount %", "Stock", "Status", "Featured", "Rating", "Created At"};
            writeHeader(sheet, headers);
            int rowNum = 1;
            for (Product p : products) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(p.getId());
                row.createCell(1).setCellValue(p.getName());
                row.createCell(2).setCellValue(p.getSku());
                row.createCell(3).setCellValue(p.getCategory() != null ? p.getCategory().getName() : "");
                row.createCell(4).setCellValue(p.getBrand() != null ? p.getBrand() : "");
                row.createCell(5).setCellValue(p.getPrice().doubleValue());
                row.createCell(6).setCellValue(p.getOriginalPrice() != null ? p.getOriginalPrice().doubleValue() : 0);
                row.createCell(7).setCellValue(p.getDiscountPercent().doubleValue());
                row.createCell(8).setCellValue(p.getStockQuantity());
                row.createCell(9).setCellValue(p.getStatus());
                row.createCell(10).setCellValue(p.isFeatured() ? "Yes" : "No");
                row.createCell(11).setCellValue(p.getRating().doubleValue());
                row.createCell(12).setCellValue(p.getCreatedAt() != null ? p.getCreatedAt().format(DATE_FMT) : "");
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        }
    }

    public byte[] generateOrderReport(OrderStatus status, LocalDateTime start, LocalDateTime end) throws IOException {
        List<Order> orders = orderRepository.searchAdmin(status, null, null, start, end,
                PageRequest.of(0, 10000)).getContent();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Orders");
            String[] headers = {"Order Number", "Customer", "Email", "Status", "Payment Status",
                    "Subtotal", "Discount", "Shipping", "Tax", "Total", "Items", "Created At"};
            writeHeader(sheet, headers);
            int rowNum = 1;
            for (Order o : orders) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(o.getOrderNumber());
                row.createCell(1).setCellValue(o.getUser() != null ? o.getUser().getFullName() : o.getFullName());
                row.createCell(2).setCellValue(o.getUser() != null ? o.getUser().getEmail() : "");
                row.createCell(3).setCellValue(o.getStatus().name());
                row.createCell(4).setCellValue(o.getPaymentStatus().name());
                row.createCell(5).setCellValue(o.getSubtotal().doubleValue());
                row.createCell(6).setCellValue(o.getDiscount().doubleValue());
                row.createCell(7).setCellValue(o.getShipping().doubleValue());
                row.createCell(8).setCellValue(o.getTax().doubleValue());
                row.createCell(9).setCellValue(o.getTotal().doubleValue());
                row.createCell(10).setCellValue(o.getItems().size());
                row.createCell(11).setCellValue(o.getCreatedAt() != null ? o.getCreatedAt().format(DATE_FMT) : "");
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        }
    }

    public byte[] generateCustomerReport(LocalDateTime start, LocalDateTime end) throws IOException {
        List<User> users = userRepository.findAll();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Customers");
            String[] headers = {"ID", "Name", "Email", "Mobile", "Role", "Status", "Created At"};
            writeHeader(sheet, headers);
            int rowNum = 1;
            for (User u : users) {
                if (start != null && u.getCreatedAt() != null && u.getCreatedAt().isBefore(start)) continue;
                if (end != null && u.getCreatedAt() != null && u.getCreatedAt().isAfter(end)) continue;
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(u.getId());
                row.createCell(1).setCellValue(u.getFullName());
                row.createCell(2).setCellValue(u.getEmail());
                row.createCell(3).setCellValue(u.getMobile());
                row.createCell(4).setCellValue(u.getRole().name());
                row.createCell(5).setCellValue(u.getStatus().name());
                row.createCell(6).setCellValue(u.getCreatedAt() != null ? u.getCreatedAt().format(DATE_FMT) : "");
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        }
    }

    public byte[] generateSalesReport(LocalDateTime start, LocalDateTime end) throws IOException {
        List<Order> orders = orderRepository.searchAdmin(null, null, null, start, end,
                PageRequest.of(0, 10000)).getContent();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Sales");
            String[] headers = {"Date", "Orders", "Revenue", "Avg Order Value"};
            writeHeader(sheet, headers);
            java.util.Map<LocalDate, java.util.List<Order>> byDate = orders.stream()
                    .filter(o -> o.getPaymentStatus() == com.mymart.order.entity.PaymentStatus.PAID)
                    .collect(java.util.stream.Collectors.groupingBy(o -> o.getCreatedAt().toLocalDate()));
            int rowNum = 1;
            for (var entry : new java.util.TreeMap<>(byDate).entrySet()) {
                Row row = sheet.createRow(rowNum++);
                BigDecimal revenue = entry.getValue().stream()
                        .map(Order::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
                row.createCell(0).setCellValue(entry.getKey().format(DATE_ONLY));
                row.createCell(1).setCellValue(entry.getValue().size());
                row.createCell(2).setCellValue(revenue.doubleValue());
                row.createCell(3).setCellValue(entry.getValue().isEmpty() ? 0
                        : revenue.divide(BigDecimal.valueOf(entry.getValue().size()), 2,
                        java.math.RoundingMode.HALF_UP).doubleValue());
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        }
    }

    public byte[] generateInventoryReport(Long categoryId, String stockStatus) throws IOException {
        Boolean inStock = "in_stock".equals(stockStatus) ? Boolean.TRUE
                : "out_of_stock".equals(stockStatus) ? Boolean.FALSE : null;
        List<Product> products = productRepository.search("ACTIVE", categoryId, null, null, null,
                inStock, null, null, PageRequest.of(0, 10000)).getContent();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Inventory");
            String[] headers = {"ID", "Name", "SKU", "Category", "Stock", "Price", "Status"};
            writeHeader(sheet, headers);
            int rowNum = 1;
            for (Product p : products) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(p.getId());
                row.createCell(1).setCellValue(p.getName());
                row.createCell(2).setCellValue(p.getSku());
                row.createCell(3).setCellValue(p.getCategory() != null ? p.getCategory().getName() : "");
                row.createCell(4).setCellValue(p.getStockQuantity());
                row.createCell(5).setCellValue(p.getPrice().doubleValue());
                row.createCell(6).setCellValue(p.getStockQuantity() <= 0 ? "OUT_OF_STOCK"
                        : p.getStockQuantity() <= 5 ? "LOW_STOCK" : "IN_STOCK");
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        }
    }

    private void writeHeader(Sheet sheet, String[] headers) {
        Row header = sheet.createRow(0);
        CellStyle style = sheet.getWorkbook().createCellStyle();
        Font font = sheet.getWorkbook().createFont();
        font.setBold(true);
        style.setFont(font);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
    }

    private void autosize(Sheet sheet, int columns) {
        for (int i = 0; i < columns; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
