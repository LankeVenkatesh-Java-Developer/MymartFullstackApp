package com.mymart.ai.tools;

import com.mymart.ai.client.AdminClient;
import com.mymart.ai.client.CatalogClient;
import com.mymart.ai.client.IdentityClient;
import com.mymart.ai.client.OrderClient;
import com.mymart.ai.client.dto.OrderSummary;
import com.mymart.ai.client.dto.ProductSummary;
import com.mymart.ai.client.dto.SellerProfileSummary;
import com.mymart.ai.context.AiUserContext;
import com.mymart.ai.context.ProductCollector;
import com.mymart.ai.service.PolicyService;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controlled backend tools exposed to the LLM via Spring AI tool calling.
 *
 * Rules enforced here:
 * - All data comes from existing services (catalog, commerce, identity,
 *   platform) through their public/internal APIs — never the database directly.
 * - The AI never fabricates prices, stock or order status; tools return real
 *   service responses or explicit error messages.
 * - Role checks are applied before calling role-restricted services, and the
 *   downstream services re-validate the forwarded JWT anyway (defense in depth).
 * - Tools are read-only. Any order/payment/cart mutation requires explicit user
 *   confirmation in the UI and is NOT exposed as a tool.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShoppingTools {

    private final CatalogClient catalogClient;
    private final OrderClient orderClient;
    private final IdentityClient identityClient;
    private final AdminClient adminClient;
    private final PolicyService policyService;

    // ------------------------------------------------------------------
    // Product tools (any authenticated user)
    // ------------------------------------------------------------------

    @Tool(description = "Search the MyMart product catalog by keyword. Optionally filter by maximum price in INR. "
            + "Returns real products with id, name, price, rating and stock. Use this whenever the user wants to "
            + "find, buy, or browse products.")
    public String searchProducts(
            @ToolParam(description = "Product keywords, e.g. 'wireless headphones' or 'running shoes'") String keyword,
            @ToolParam(description = "Optional maximum price in INR, e.g. 2000") Integer maxPrice) {
        try {
            ApiResponse<PageResponse<ProductSummary>> response = catalogClient.searchProducts(
                    keyword, "ACTIVE", null, 1, 8);
            if (response == null || !response.isSuccess() || response.getData() == null
                    || response.getData().getContent() == null) {
                return "Product search is temporarily unavailable. Please try again later.";
            }
            List<ProductSummary> products = response.getData().getContent().stream()
                    .filter(p -> maxPrice == null || p.getPrice() == null
                            || p.getPrice().compareTo(BigDecimal.valueOf(maxPrice)) <= 0)
                    .limit(6)
                    .collect(Collectors.toList());
            products.forEach(ProductCollector::add);
            if (products.isEmpty()) {
                return "No active products found for '" + keyword + "'"
                        + (maxPrice != null ? " under ₹" + maxPrice : "") + ".";
            }
            return products.stream().map(this::formatProduct).collect(Collectors.joining("\n"));
        } catch (Exception e) {
            log.warn("searchProducts tool failed: {}", e.getMessage());
            return "Product search failed. Please try again later.";
        }
    }

    @Tool(description = "Get full details of a single product by its numeric product id, including description, "
            + "price, stock and rating.")
    public String getProductDetails(
            @ToolParam(description = "Numeric product id, e.g. 12") Long productId) {
        try {
            ApiResponse<ProductSummary> response = catalogClient.getProduct(productId);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                return "Product " + productId + " was not found.";
            }
            ProductSummary p = response.getData();
            ProductCollector.add(p);
            return formatProduct(p)
                    + "\nCategory id: " + p.getCategoryId()
                    + "\nBrand: " + (p.getBrand() != null ? p.getBrand() : "n/a")
                    + "\nStock: " + p.getStockQuantity()
                    + "\nIn stock: " + (p.getStockQuantity() > 0 ? "yes" : "no");
        } catch (Exception e) {
            log.warn("getProductDetails tool failed: {}", e.getMessage());
            return "Could not fetch product details. Please try again later.";
        }
    }

    @Tool(description = "Compare 2 or more products side by side by their numeric product ids. "
            + "Use after searchProducts when the user asks to compare products.")
    public String compareProducts(
            @ToolParam(description = "List of numeric product ids to compare, e.g. [3, 7]") List<Long> productIds) {
        if (productIds == null || productIds.size() < 2) {
            return "Please provide at least two product ids to compare.";
        }
        try {
            ApiResponse<List<ProductSummary>> response = catalogClient.getProductsByIds(
                    productIds.stream().limit(4).toList());
            if (response == null || !response.isSuccess() || response.getData() == null
                    || response.getData().isEmpty()) {
                return "None of the requested products were found.";
            }
            List<ProductSummary> products = response.getData();
            products.forEach(ProductCollector::add);
            return products.stream().map(this::formatProduct).collect(Collectors.joining("\n"));
        } catch (Exception e) {
            log.warn("compareProducts tool failed: {}", e.getMessage());
            return "Product comparison failed. Please try again later.";
        }
    }

    // ------------------------------------------------------------------
    // Order tools (customers see only their own orders — enforced downstream)
    // ------------------------------------------------------------------

    @Tool(description = "List the current customer's recent orders with status, total and date. "
            + "Use when the user asks about their orders or order history.")
    public String getMyOrders(
            @ToolParam(description = "Maximum number of orders to return, default 5") Integer limit) {
        AiUserContext ctx = requireUser("order history");
        if (ctx == null) return accessDenied("order history");
        if (!ctx.isCustomer() && !ctx.isAdmin()) {
            return "Only customer accounts have orders. Sellers manage products from the seller dashboard.";
        }
        try {
            int size = limit == null ? 5 : Math.min(Math.max(limit, 1), 10);
            ApiResponse<PageResponse<OrderSummary>> response = orderClient.getMyOrders(null, 1, size);
            if (response == null || !response.isSuccess() || response.getData() == null
                    || response.getData().getContent() == null || response.getData().getContent().isEmpty()) {
                return "You have no orders yet.";
            }
            return response.getData().getContent().stream()
                    .map(this::formatOrder)
                    .collect(Collectors.joining("\n"));
        } catch (Exception e) {
            log.warn("getMyOrders tool failed: {}", e.getMessage());
            return "Could not load your orders right now. Please try again later.";
        }
    }

    @Tool(description = "Get the status, payment status and tracking info of a specific order by its numeric "
            + "order id. Customers can only view their own orders.")
    public String getOrderStatus(
            @ToolParam(description = "Numeric order id") Long orderId) {
        AiUserContext ctx = requireUser("order status");
        if (ctx == null) return accessDenied("order status");
        if (!ctx.isCustomer() && !ctx.isAdmin()) {
            return "Only customer accounts have orders.";
        }
        try {
            ApiResponse<OrderSummary> response = orderClient.getOrder(orderId);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                return "Order " + orderId + " was not found, or it does not belong to you.";
            }
            return formatOrder(response.getData());
        } catch (Exception e) {
            log.warn("getOrderStatus tool failed: {}", e.getMessage());
            return "Could not load that order right now. Please try again later.";
        }
    }

    // ------------------------------------------------------------------
    // Policy tools (any authenticated user)
    // ------------------------------------------------------------------

    @Tool(description = "Get MyMart's shipping policy: delivery, charges, free shipping threshold and tracking.")
    public String getShippingPolicy() {
        return policyService.shippingPolicy();
    }

    @Tool(description = "Get MyMart's return and refund policy: return window, conditions and refund process.")
    public String getReturnPolicy() {
        return policyService.returnPolicy();
    }

    // ------------------------------------------------------------------
    // Seller tool (SELLER role only)
    // ------------------------------------------------------------------

    @Tool(description = "Get the current seller's store profile: store name, status, contact and location. "
            + "Only for seller accounts.")
    public String getSellerProfile() {
        AiUserContext ctx = requireUser("seller profile");
        if (ctx == null) return accessDenied("seller profile");
        if (!ctx.isSeller() && !ctx.isAdmin()) {
            return "This information is only available to seller accounts.";
        }
        try {
            ApiResponse<SellerProfileSummary> response = identityClient.getMySellerProfile();
            if (response == null || !response.isSuccess() || response.getData() == null) {
                return "Seller profile not found. If you just registered, your account may still be pending approval.";
            }
            SellerProfileSummary s = response.getData();
            return "Store: " + s.getStoreName()
                    + "\nStatus: " + s.getStatus()
                    + (s.getRejectionReason() != null ? "\nRejection reason: " + s.getRejectionReason() : "")
                    + "\nContact email: " + s.getContactEmail()
                    + "\nLocation: " + (s.getCity() != null ? s.getCity() + ", " : "") + (s.getState() != null ? s.getState() : "")
                    + "\nMember since: " + s.getCreatedAt();
        } catch (Exception e) {
            log.warn("getSellerProfile tool failed: {}", e.getMessage());
            return "Could not load the seller profile right now. Please try again later.";
        }
    }

    // ------------------------------------------------------------------
    // Admin tool (ADMIN role only)
    // ------------------------------------------------------------------

    @Tool(description = "Get MyMart admin dashboard summary statistics: total users, orders, revenue and "
            + "pending items. Only for admin accounts.")
    public String getAdminDashboardStats() {
        AiUserContext ctx = requireUser("admin dashboard");
        if (ctx == null) return accessDenied("admin dashboard");
        if (!ctx.isAdmin()) {
            return "Admin dashboard statistics are only available to admin accounts.";
        }
        try {
            ApiResponse<Map<String, Object>> response = adminClient.getDashboardStats();
            if (response == null || !response.isSuccess() || response.getData() == null) {
                return "Dashboard statistics are temporarily unavailable.";
            }
            StringBuilder sb = new StringBuilder("Admin dashboard stats:\n");
            response.getData().forEach((k, v) -> sb.append("- ").append(k).append(": ").append(v).append('\n'));
            return sb.toString().trim();
        } catch (Exception e) {
            log.warn("getAdminDashboardStats tool failed: {}", e.getMessage());
            return "Could not load dashboard statistics right now. Please try again later.";
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private AiUserContext requireUser(String feature) {
        AiUserContext ctx = AiUserContext.get();
        if (ctx == null || ctx.getUserId() == null) {
            log.warn("AI tool '{}' invoked without user context", feature);
        }
        return ctx;
    }

    private String accessDenied(String feature) {
        return "I need you to be logged in to help with " + feature + ". Please log in and try again.";
    }

    private String formatProduct(ProductSummary p) {
        StringBuilder sb = new StringBuilder();
        sb.append("id=").append(p.getId())
                .append(" | ").append(p.getName())
                .append(" | ₹").append(p.getPrice());
        if (p.getOriginalPrice() != null && p.getOriginalPrice().compareTo(p.getPrice()) > 0) {
            sb.append(" (was ₹").append(p.getOriginalPrice()).append(")");
        }
        if (p.getRating() != null) {
            sb.append(" | rating ").append(p.getRating());
            if (p.getReviewCount() != null) {
                sb.append(" (").append(p.getReviewCount()).append(" reviews)");
            }
        }
        sb.append(" | stock ").append(p.getStockQuantity());
        return sb.toString();
    }

    private String formatOrder(OrderSummary o) {
        return "Order " + o.getOrderNumber() + " (id=" + o.getId() + ")"
                + "\nStatus: " + o.getStatus()
                + " | Payment: " + o.getPaymentStatus()
                + " | Total: ₹" + o.getTotal()
                + " | Placed: " + o.getCreatedAt()
                + (o.getEstimatedDelivery() != null ? "\nEstimated delivery: " + o.getEstimatedDelivery() : "")
                + (o.getTrackingNumber() != null ? "\nTracking: " + o.getTrackingNumber() : "");
    }
}
