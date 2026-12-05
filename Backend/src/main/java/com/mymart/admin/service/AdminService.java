package com.mymart.admin.service;

import com.mymart.auth.dto.UserResponse;
import com.mymart.auth.service.AuthService;
import com.mymart.common.response.PageResponse;
import com.mymart.order.dto.OrderResponse;
import com.mymart.order.entity.Order;
import com.mymart.order.entity.OrderStatus;
import com.mymart.order.repository.OrderRepository;
import com.mymart.order.service.OrderService;
import com.mymart.product.dto.ProductResponse;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.product.service.ProductService;
import com.mymart.user.entity.User;
import com.mymart.user.entity.UserStatus;
import com.mymart.user.repository.UserRepository;
import com.mymart.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderService orderService;
    private final ProductService productService;
    private final UserService userService;

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRevenue", orderRepository.sumPaidRevenue());
        stats.put("totalOrders", orderRepository.count());
        stats.put("totalCustomers", userRepository.count());
        stats.put("totalProducts", productRepository.countByStatus("ACTIVE"));
        stats.put("pendingOrders", orderRepository.countByStatus(OrderStatus.PAYMENT_PENDING)
                + orderRepository.countByStatus(OrderStatus.CONFIRMED)
                + orderRepository.countByStatus(OrderStatus.PROCESSING));
        stats.put("lowStockProducts", productRepository.findLowStock(5, PageRequest.of(0, 100)).size());
        return stats;
    }

    public Map<String, Object> getRevenueChart(String period) {
        List<Map<String, Object>> data = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = "weekly".equals(period) ? DateTimeFormatter.ofPattern("yyyy-'W'ww")
                : "daily".equals(period) ? DateTimeFormatter.ofPattern("yyyy-MM-dd")
                : DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = 11; i >= 0; i--) {
            LocalDateTime start;
            LocalDateTime end;
            String label;
            if ("weekly".equals(period)) {
                LocalDate weekStart = today.minusWeeks(i).with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
                start = weekStart.atStartOfDay();
                end = weekStart.plusWeeks(1).atStartOfDay();
                label = weekStart.format(fmt);
            } else if ("daily".equals(period)) {
                LocalDate day = today.minusDays(i);
                start = day.atStartOfDay();
                end = day.plusDays(1).atStartOfDay();
                label = day.format(fmt);
            } else {
                LocalDate monthStart = today.minusMonths(i).withDayOfMonth(1);
                start = monthStart.atStartOfDay();
                end = monthStart.plusMonths(1).atStartOfDay();
                label = monthStart.format(fmt);
            }
            BigDecimal revenue = orderRepository.sumRevenueBetween(start, end);
            data.add(Map.of("period", label, "revenue", revenue));
        }
        return Map.of("data", data);
    }

    public Map<String, Object> getOrdersChart(String period) {
        List<Map<String, Object>> data = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = "weekly".equals(period) ? DateTimeFormatter.ofPattern("yyyy-'W'ww")
                : "daily".equals(period) ? DateTimeFormatter.ofPattern("yyyy-MM-dd")
                : DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = 11; i >= 0; i--) {
            LocalDateTime start;
            LocalDateTime end;
            String label;
            if ("weekly".equals(period)) {
                LocalDate weekStart = today.minusWeeks(i).with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
                start = weekStart.atStartOfDay();
                end = weekStart.plusWeeks(1).atStartOfDay();
                label = weekStart.format(fmt);
            } else if ("daily".equals(period)) {
                LocalDate day = today.minusDays(i);
                start = day.atStartOfDay();
                end = day.plusDays(1).atStartOfDay();
                label = day.format(fmt);
            } else {
                LocalDate monthStart = today.minusMonths(i).withDayOfMonth(1);
                start = monthStart.atStartOfDay();
                end = monthStart.plusMonths(1).atStartOfDay();
                label = monthStart.format(fmt);
            }
            long count = orderRepository.countOrdersBetween(start, end);
            data.add(Map.of("period", label, "orders", count));
        }
        return Map.of("data", data);
    }

    public Map<String, Object> getCategoryDistribution() {
        List<Product> products = productRepository.search("ACTIVE", null, null, null, null,
                null, null, null, PageRequest.of(0, 10000)).getContent();
        Map<String, Long> distribution = products.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getCategory() != null ? p.getCategory().getName() : "Uncategorized",
                        LinkedHashMap::new, Collectors.counting()));
        List<Map<String, Object>> data = distribution.entrySet().stream()
                .map(e -> Map.<String, Object>of("name", e.getKey(), "value", e.getValue()))
                .toList();
        return Map.of("data", data);
    }

    public Map<String, Object> getTopSellingProducts(int limit) {
        Pageable pageable = PageRequest.of(0, Math.min(limit, 50));
        List<Product> products = productRepository.findBestSellers(pageable);
        if (products.isEmpty()) {
            products = productRepository.findAll(pageable).getContent();
        }
        List<ProductResponse> responses = products.stream().map(productService::toResponse).toList();
        return Map.of("products", responses);
    }

    public Map<String, Object> getRecentOrders(int limit) {
        Pageable pageable = PageRequest.of(0, Math.min(limit, 50), Sort.by(Sort.Direction.DESC, "createdAt"));
        List<OrderResponse> orders = orderRepository.findAll(pageable).getContent().stream()
                .map(orderService::toResponse).toList();
        return Map.of("orders", orders);
    }

    public Map<String, Object> getRecentCustomers(int limit) {
        Pageable pageable = PageRequest.of(0, Math.min(limit, 50), Sort.by(Sort.Direction.DESC, "createdAt"));
        List<UserResponse> customers = userRepository.findAll(pageable).getContent().stream()
                .map(AuthService::toUserResponse).toList();
        return Map.of("customers", customers);
    }

    public Map<String, Object> getLowStockProducts() {
        List<Product> products = productRepository.findLowStock(5, PageRequest.of(0, 50));
        List<ProductResponse> responses = products.stream().map(productService::toResponse).toList();
        return Map.of("products", responses);
    }

    public PageResponse<UserResponse> getCustomers(String search, String status, int page, int limit) {
        return userService.getAllUsers(search, status, "CUSTOMER", page, limit);
    }

    public PageResponse<OrderResponse> getCustomerOrders(Long customerId, int page, int limit) {
        return orderService.getAdminOrders(null, customerId, null, null, null, page, limit);
    }
}
