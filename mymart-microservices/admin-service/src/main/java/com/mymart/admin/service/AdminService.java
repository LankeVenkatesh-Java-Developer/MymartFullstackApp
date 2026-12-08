package com.mymart.admin.service;

import com.mymart.admin.client.CategoryClient;
import com.mymart.admin.client.OrderClient;
import com.mymart.admin.client.ProductClient;
import com.mymart.admin.client.UserClient;
import com.mymart.common.response.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates dashboard data from order/product/user/category services.
 * Replaces the monolith AdminService which queried all tables directly.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final OrderClient orderClient;
    private final ProductClient productClient;
    private final UserClient userClient;
    private final CategoryClient categoryClient;

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        var orderStats = orderClient.getStats();
        if (orderStats != null && orderStats.isSuccess() && orderStats.getData() != null) {
            stats.putAll(orderStats.getData());
        }

        var productStats = productClient.getStats();
        if (productStats != null && productStats.isSuccess() && productStats.getData() != null) {
            Map<String, Object> p = productStats.getData();
            stats.put("totalProducts", p.getOrDefault("totalActive", 0));
            stats.put("lowStockProducts", p.getOrDefault("lowStockCount", 0));
        }

        var customerCount = userClient.countByRole("CUSTOMER");
        if (customerCount != null && customerCount.isSuccess() && customerCount.getData() != null) {
            stats.put("totalCustomers", customerCount.getData().getOrDefault("count", 0));
        }

        return stats;
    }

    public Map<String, Object> getRevenueChart(String period) {
        var response = orderClient.getRevenueChart(period);
        return response != null && response.isSuccess() && response.getData() != null
                ? response.getData() : Map.of("data", List.of());
    }

    public Map<String, Object> getOrdersChart(String period) {
        var response = orderClient.getOrdersChart(period);
        return response != null && response.isSuccess() && response.getData() != null
                ? response.getData() : Map.of("data", List.of());
    }

    public Map<String, Object> getCategoryDistribution() {
        var distribution = productClient.getCategoryDistribution();
        var categoryMap = categoryClient.getCategoryMap();
        Map<Long, String> names = categoryMap != null && categoryMap.isSuccess() && categoryMap.getData() != null
                ? categoryMap.getData() : Map.of();

        List<Map<String, Object>> data = new ArrayList<>();
        if (distribution != null && distribution.isSuccess() && distribution.getData() != null) {
            for (Map<String, Object> row : distribution.getData()) {
                Object categoryId = row.get("categoryId");
                String name = "Uncategorized";
                if (categoryId instanceof Number) {
                    name = names.getOrDefault(((Number) categoryId).longValue(), "Uncategorized");
                }
                data.add(Map.of("name", name, "value", row.getOrDefault("count", 0)));
            }
        }
        return Map.of("data", data);
    }

    public Map<String, Object> getTopSellingProducts(int limit) {
        var response = productClient.getTopProducts(limit);
        List<Map<String, Object>> products = response != null && response.isSuccess() && response.getData() != null
                ? response.getData() : List.of();
        return Map.of("products", products);
    }

    public Map<String, Object> getRecentOrders(int limit) {
        var response = orderClient.getRecentOrders(limit);
        List<Map<String, Object>> orders = response != null && response.isSuccess() && response.getData() != null
                ? response.getData() : List.of();
        return Map.of("orders", orders);
    }

    public Map<String, Object> getRecentCustomers(int limit) {
        var response = userClient.getRecentUsers(limit);
        List<Map<String, Object>> customers = response != null && response.isSuccess() && response.getData() != null
                ? response.getData() : List.of();
        return Map.of("customers", customers);
    }

    public Map<String, Object> getLowStockProducts() {
        var response = productClient.getLowStock(5, 50);
        List<Map<String, Object>> products = response != null && response.isSuccess() && response.getData() != null
                ? response.getData() : List.of();
        return Map.of("products", products);
    }

    public PageResponse<Map<String, Object>> getCustomers(String search, String status, int page, int limit) {
        var response = userClient.getUsers(search, status, "CUSTOMER", page, limit);
        if (response != null && response.isSuccess() && response.getData() != null) {
            return response.getData();
        }
        return PageResponse.<Map<String, Object>>builder()
                .content(List.of())
                .page(page)
                .limit(limit)
                .total(0)
                .totalPages(0)
                .build();
    }

    public Map<String, Object> updateCustomerStatus(Long id, Map<String, Object> body) {
        var response = userClient.updateStatus(id, body);
        if (response != null && response.isSuccess() && response.getData() != null) {
            return response.getData();
        }
        throw new com.mymart.common.exception.BadRequestException(
                response != null ? response.getMessage() : "User service unavailable");
    }

    public PageResponse<Map<String, Object>> getCustomerOrders(Long customerId, int page, int limit) {
        var response = orderClient.getCustomerOrders(customerId, page, limit);
        if (response != null && response.isSuccess() && response.getData() != null) {
            return response.getData();
        }
        return PageResponse.<Map<String, Object>>builder()
                .content(List.of())
                .page(page)
                .limit(limit)
                .total(0)
                .totalPages(0)
                .build();
    }
}
