package com.mymart.ai.tools;

import com.mymart.ai.client.AdminClient;
import com.mymart.ai.client.CatalogClient;
import com.mymart.ai.client.IdentityClient;
import com.mymart.ai.client.OrderClient;
import com.mymart.ai.client.dto.OrderSummary;
import com.mymart.ai.client.dto.ProductSummary;
import com.mymart.ai.context.AiUserContext;
import com.mymart.ai.context.ProductCollector;
import com.mymart.ai.service.PolicyService;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingToolsTest {

    @Mock CatalogClient catalogClient;
    @Mock OrderClient orderClient;
    @Mock IdentityClient identityClient;
    @Mock AdminClient adminClient;

    private ShoppingTools tools;

    @BeforeEach
    void setUp() {
        tools = new ShoppingTools(catalogClient, orderClient, identityClient, adminClient, new PolicyService());
        ProductCollector.clear();
    }

    @AfterEach
    void tearDown() {
        AiUserContext.clear();
        ProductCollector.clear();
    }

    private ProductSummary product(Long id, String name, String price) {
        return ProductSummary.builder()
                .id(id).name(name).price(new BigDecimal(price))
                .rating(new BigDecimal("4.5")).reviewCount(10).stockQuantity(5)
                .build();
    }

    // ---------------- searchProducts ----------------

    @Test
    void searchProductsReturnsRealProductsAndCollectsThem() {
        PageResponse<ProductSummary> page = PageResponse.<ProductSummary>builder()
                .content(List.of(product(1L, "Power Bank", "1499"), product(2L, "Charger", "499")))
                .page(1).limit(8).total(2).totalPages(1).build();
        when(catalogClient.searchProducts(eq("power bank"), eq("ACTIVE"), isNull(), eq(1), eq(8)))
                .thenReturn(ApiResponse.success(page));

        String result = tools.searchProducts("power bank", null);

        assertTrue(result.contains("Power Bank"));
        assertTrue(result.contains("₹1499"));
        assertEquals(2, ProductCollector.drain(6).size());
    }

    @Test
    void searchProductsFiltersByMaxPrice() {
        PageResponse<ProductSummary> page = PageResponse.<ProductSummary>builder()
                .content(List.of(product(1L, "Expensive", "5000"), product(2L, "Cheap", "499")))
                .page(1).limit(8).total(2).totalPages(1).build();
        when(catalogClient.searchProducts(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(ApiResponse.success(page));

        String result = tools.searchProducts("gadget", 1000);

        assertTrue(result.contains("Cheap"));
        assertFalse(result.contains("Expensive"));
    }

    @Test
    void searchProductsHandlesServiceFailure() {
        when(catalogClient.searchProducts(any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new RuntimeException("catalog down"));

        String result = tools.searchProducts("laptop", null);

        assertTrue(result.contains("failed") || result.contains("unavailable"));
    }

    // ---------------- order tools: privacy ----------------

    @Test
    void getMyOrdersRequiresLogin() {
        String result = tools.getMyOrders(5);
        assertTrue(result.contains("log in"));
        verifyNoInteractions(orderClient);
    }

    @Test
    void getMyOrdersRejectsSellerRole() {
        AiUserContext.set(new AiUserContext(10L, "SELLER", "jwt"));
        String result = tools.getMyOrders(5);
        assertTrue(result.contains("customer"));
        verifyNoInteractions(orderClient);
    }

    @Test
    void getMyOrdersReturnsCustomerOrders() {
        AiUserContext.set(new AiUserContext(10L, "CUSTOMER", "jwt"));
        OrderSummary order = new OrderSummary();
        order.setId(7L);
        order.setOrderNumber("MM-1007");
        order.setStatus("SHIPPED");
        order.setTotal(new BigDecimal("1299"));
        PageResponse<OrderSummary> page = PageResponse.<OrderSummary>builder()
                .content(List.of(order)).page(1).limit(5).total(1).totalPages(1).build();
        when(orderClient.getMyOrders(isNull(), eq(1), eq(5))).thenReturn(ApiResponse.success(page));

        String result = tools.getMyOrders(5);

        assertTrue(result.contains("MM-1007"));
        assertTrue(result.contains("SHIPPED"));
    }

    @Test
    void getOrderStatusDelegatesOwnershipToDownstream() {
        AiUserContext.set(new AiUserContext(10L, "CUSTOMER", "jwt"));
        OrderSummary order = new OrderSummary();
        order.setId(7L);
        order.setOrderNumber("MM-1007");
        order.setStatus("DELIVERED");
        when(orderClient.getOrder(7L)).thenReturn(ApiResponse.success(order));

        String result = tools.getOrderStatus(7L);

        assertTrue(result.contains("DELIVERED"));
        // The tool must call the public API (JWT forwarded) — never an internal
        // endpoint that would bypass ownership checks.
        verify(orderClient).getOrder(7L);
    }

    // ---------------- admin tool ----------------

    @Test
    void adminStatsRejectsNonAdmin() {
        AiUserContext.set(new AiUserContext(10L, "CUSTOMER", "jwt"));
        String result = tools.getAdminDashboardStats();
        assertTrue(result.contains("admin"));
        verifyNoInteractions(adminClient);
    }

    @Test
    void adminStatsReturnsDataForAdmin() {
        AiUserContext.set(new AiUserContext(1L, "ADMIN", "jwt"));
        when(adminClient.getDashboardStats()).thenReturn(ApiResponse.success(Map.of("totalOrders", 42)));

        String result = tools.getAdminDashboardStats();

        assertTrue(result.contains("totalOrders"));
        assertTrue(result.contains("42"));
    }

    // ---------------- seller tool ----------------

    @Test
    void sellerProfileRejectsCustomer() {
        AiUserContext.set(new AiUserContext(10L, "CUSTOMER", "jwt"));
        String result = tools.getSellerProfile();
        assertTrue(result.contains("seller"));
        verifyNoInteractions(identityClient);
    }

    // ---------------- policies ----------------

    @Test
    void policyToolsReturnPolicyText() {
        assertTrue(tools.getShippingPolicy().contains("Shipping"));
        assertTrue(tools.getReturnPolicy().contains("Return"));
    }
}
