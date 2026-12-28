package com.mymart.order.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ForbiddenException;
import com.mymart.common.exception.InsufficientStockException;
import com.mymart.common.exception.InvalidOrderStateException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.order.client.InventoryClient;
import com.mymart.order.client.ProductClient;
import com.mymart.order.client.UserClient;
import com.mymart.order.client.dto.AddressResponse;
import com.mymart.order.client.dto.ProductSummary;
import com.mymart.order.client.dto.UserSummary;
import com.mymart.order.internal.CartOperationsAdapter;
import com.mymart.order.dto.*;
import com.mymart.order.entity.*;
import com.mymart.order.event.OrderEventPublisher;
import com.mymart.order.repository.OrderRepository;
import com.mymart.order.repository.OrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private static final double FREE_SHIPPING_THRESHOLD = 999.0;
    private static final double SHIPPING_FEE = 50.0;
    private static final double TAX_RATE = 0.18;

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final ProductClient productClient;
    private final UserClient userClient;
    private final CartOperationsAdapter cartClient;
    private final InventoryClient inventoryClient;
    private final OrderEventPublisher eventPublisher;

    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.CREATED, EnumSet.of(OrderStatus.PAYMENT_PENDING, OrderStatus.CONFIRMED, OrderStatus.CANCELLED, OrderStatus.PAYMENT_FAILED),
            OrderStatus.PAYMENT_PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.PAYMENT_FAILED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, EnumSet.of(OrderStatus.OUT_FOR_DELIVERY),
            OrderStatus.OUT_FOR_DELIVERY, EnumSet.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, EnumSet.of(OrderStatus.REFUNDED),
            OrderStatus.PAYMENT_FAILED, EnumSet.of(OrderStatus.PAYMENT_PENDING, OrderStatus.CANCELLED),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.REFUNDED, EnumSet.noneOf(OrderStatus.class)
    );

    private static final Set<OrderStatus> CUSTOMER_CANCELLABLE = EnumSet.of(
            OrderStatus.CREATED, OrderStatus.PAYMENT_PENDING, OrderStatus.CONFIRMED);

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserSummary user = getUser(userId);
        AddressResponse address = getAddress(request.getAddressId());
        if (address.getUserId() == null || !address.getUserId().equals(userId)) {
            throw new BadRequestException("Invalid delivery address");
        }

        // Aggregate quantities per product
        Map<Long, Integer> qtyByProduct = new LinkedHashMap<>();
        for (OrderItemRequest item : request.getItems()) {
            qtyByProduct.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }

        // Load products and validate stock
        Map<Long, ProductSummary> products = getProducts(new ArrayList<>(qtyByProduct.keySet()));
        for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
            ProductSummary product = products.get(entry.getKey());
            if (product == null) {
                throw new BadRequestException("Product not found: " + entry.getKey());
            }
            if (!"ACTIVE".equals(product.getStatus())) {
                throw new BadRequestException("Product is not available: " + product.getName());
            }
            if (product.getStockQuantity() < entry.getValue()) {
                throw new InsufficientStockException(
                        "Insufficient stock for " + product.getName() + ". Available: " + product.getStockQuantity());
            }
        }

        // Calculate totals from DB prices - never trust client amounts
        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
            ProductSummary p = products.get(entry.getKey());
            int qty = entry.getValue();
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            orderItems.add(OrderItem.builder()
                    .productId(p.getId())
                    .productName(p.getName())
                    .sku(p.getSku())
                    .price(p.getPrice())
                    .quantity(qty)
                    .total(lineTotal)
                    .build());
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);

        // Coupon via cart-service
        BigDecimal discount = BigDecimal.ZERO;
        String couponCode = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            var couponResponse = cartClient.validateCoupon(Map.of(
                    "code", request.getCouponCode().trim(),
                    "subtotal", subtotal));
            if (couponResponse == null || !couponResponse.isSuccess() || couponResponse.getData() == null) {
                throw new BadRequestException("Invalid coupon code");
            }
            Map<String, Object> couponData = couponResponse.getData();
            if (!Boolean.TRUE.equals(couponData.get("valid"))) {
                throw new BadRequestException("Coupon is not valid or has expired");
            }
            couponCode = (String) couponData.get("code");
            discount = new BigDecimal(couponData.get("discount").toString());
        }

        BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(FREE_SHIPPING_THRESHOLD)) >= 0
                ? BigDecimal.ZERO : BigDecimal.valueOf(SHIPPING_FEE);
        BigDecimal tax = subtotal.subtract(discount)
                .multiply(BigDecimal.valueOf(TAX_RATE))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.subtract(discount).add(shipping).add(tax).setScale(2, RoundingMode.HALF_UP);

        // Reserve inventory atomically via product-service
        for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
            var response = productClient.decrementStock(entry.getKey(), Map.of("quantity", entry.getValue()));
            if (response == null || !response.isSuccess()) {
                throw new InsufficientStockException(
                        "Insufficient stock for " + products.get(entry.getKey()).getName());
            }
        }

        // COD orders are confirmed immediately (payment collected on delivery);
        // online orders stay PAYMENT_PENDING until the gateway confirms payment.
        boolean isCod = request.getPaymentMethod() != null
                && "COD".equalsIgnoreCase(request.getPaymentMethod().trim());
        OrderStatus initialStatus = isCod ? OrderStatus.CONFIRMED : OrderStatus.PAYMENT_PENDING;

        try {
            String customerName = (user.getFirstName() != null ? user.getFirstName() : "")
                    + (user.getLastName() != null ? " " + user.getLastName() : "");
            customerName = customerName.trim();
            if (customerName.isEmpty()) customerName = address.getFullName();

            Order order = Order.builder()
                    .orderNumber(generateOrderNumber())
                    .userId(userId)
                    .addressId(address.getId())
                    .customerName(customerName)
                    .customerEmail(user.getEmail())
                    .fullName(address.getFullName())
                    .mobile(address.getMobile())
                    .addressLine1(address.getAddressLine1())
                    .addressLine2(address.getAddressLine2())
                    .city(address.getCity())
                    .state(address.getState())
                    .postalCode(address.getPostalCode())
                    .country(address.getCountry() != null ? address.getCountry() : "India")
                    .subtotal(subtotal)
                    .discount(discount)
                    .shipping(shipping)
                    .tax(tax)
                    .total(total)
                    .status(initialStatus)
                    .paymentMethod(request.getPaymentMethod())
                    .paymentStatus(PaymentStatus.PENDING)
                    .couponCode(couponCode)
                    .notes(request.getNotes())
                    .estimatedDelivery(LocalDate.now().plusDays(5))
                    .build();

            orderItems.forEach(order::addItem);
            Order savedOrder = orderRepository.save(order);

            recordInventoryTransactions(savedOrder, qtyByProduct, products, "RESERVATION",
                    "ORDER-RESERVE", -1);

            recordHistory(savedOrder, initialStatus,
                    isCod ? "Order created (COD - pay on delivery)" : "Order created, awaiting payment",
                    user.getEmail());

            if (couponCode != null) {
                cartClient.useCoupon(couponCode);
            }
            cartClient.clearCart(userId);

            eventPublisher.publishNotification(userId, "ORDER", "Order Created",
                    "Your order " + savedOrder.getOrderNumber() + " has been created successfully.",
                    savedOrder.getOrderNumber());
            eventPublisher.publishOrderEmail("ORDER_CONFIRMATION", userId, user.getEmail(),
                    savedOrder.getOrderNumber(), customerName, total);
            int itemCount = orderItems.stream().mapToInt(OrderItem::getQuantity).sum();
            eventPublisher.publishAdminNewOrderEmail(userId, user.getEmail(),
                    savedOrder.getOrderNumber(), customerName, total, itemCount);

            log.info("Order {} created for user {}", savedOrder.getOrderNumber(), userId);
            return toResponse(savedOrder);
        } catch (RuntimeException e) {
            // Stock was already decremented remotely - restore it before propagating
            compensateStock(qtyByProduct);
            throw e;
        }
    }

    /**
     * Best-effort stock restoration when order creation fails after the
     * remote stock reservation. Failures are logged, never swallowed silently.
     */
    private void compensateStock(Map<Long, Integer> qtyByProduct) {
        for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
            try {
                productClient.incrementStock(entry.getKey(), Map.of("quantity", entry.getValue()));
            } catch (Exception ex) {
                log.error("CRITICAL: failed to restore stock for product {} after order failure: {}",
                        entry.getKey(), ex.getMessage());
            }
        }
    }

    public PageResponse<OrderResponse> getMyOrders(String status, int page, int limit) {
        Long userId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        OrderStatus statusEnum = parseStatus(status);
        Page<Order> result = statusEnum != null
                ? orderRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, statusEnum, pageable)
                : orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public OrderResponse getOrderById(Long id) {
        Order order = findOrder(id);
        Long userId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = SecurityUtils.isAdmin();
        if (!isAdmin && !order.getUserId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this order");
        }
        return toResponse(order);
    }

    public OrderResponse getOrderByNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return getOrderById(order.getId());
    }

    public PageResponse<OrderResponse> getAdminOrders(String status, Long userId, String search,
                                                       LocalDateTime startDate, LocalDateTime endDate,
                                                       int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Order> result = orderRepository.searchAdmin(parseStatus(status), userId,
                (search == null || search.isBlank()) ? null : search.trim(), startDate, endDate, pageable);
        return PageResponse.of(result, this::toResponse);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatusUpdateRequest request, boolean isAdmin) {
        Order order = findOrder(id);
        OrderStatus newStatus = parseStatus(request.getStatus());
        if (newStatus == null) {
            throw new BadRequestException("Invalid order status: " + request.getStatus());
        }
        OrderStatus previousStatus = order.getStatus();
        transition(order, newStatus, isAdmin ? "ADMIN" : String.valueOf(SecurityUtils.getCurrentUserId()));
        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            order.setNotes(request.getNotes());
        }
        orderRepository.save(order);
        sendStatusEmail(order, previousStatus, newStatus);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long id, String reason) {
        Order order = findOrder(id);
        Long userId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = SecurityUtils.isAdmin();
        if (!isAdmin && !order.getUserId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this order");
        }
        if (!isAdmin && !CUSTOMER_CANCELLABLE.contains(order.getStatus())) {
            throw new InvalidOrderStateException("Order cannot be cancelled in status: " + order.getStatus());
        }
        if (isAdmin && (order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.REFUNDED)) {
            throw new InvalidOrderStateException("Order cannot be cancelled in status: " + order.getStatus());
        }
        transition(order, OrderStatus.CANCELLED, isAdmin ? "ADMIN" : String.valueOf(userId));
        if (reason != null && !reason.isBlank()) {
            order.setNotes((order.getNotes() != null ? order.getNotes() + " | " : "") + "Cancel reason: " + reason);
        }
        restoreInventory(order);
        orderRepository.save(order);

        eventPublisher.publishNotification(order.getUserId(), "ORDER", "Order Cancelled",
                "Your order " + order.getOrderNumber() + " has been cancelled.", order.getOrderNumber());
        eventPublisher.publishOrderEmail("ORDER_CANCELLED", order.getUserId(), order.getCustomerEmail(),
                order.getOrderNumber(), order.getCustomerName(), order.getTotal());
        return toResponse(order);
    }

    public OrderTrackingResponse getTracking(Long id) {
        Order order = findOrder(id);
        Long userId = SecurityUtils.getCurrentUserId();
        if (!SecurityUtils.isAdmin() && !order.getUserId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this order");
        }
        List<OrderTrackingResponse.StatusHistoryEntry> timeline = historyRepository
                .findByOrder_IdOrderByCreatedAtAsc(order.getId()).stream()
                .map(h -> OrderTrackingResponse.StatusHistoryEntry.builder()
                        .status(h.getStatus())
                        .description(h.getDescription())
                        .changedBy(h.getChangedBy())
                        .timestamp(h.getCreatedAt())
                        .build())
                .toList();
        return OrderTrackingResponse.builder()
                .orderNumber(order.getOrderNumber())
                .status(order.getStatus().name())
                .paymentStatus(order.getPaymentStatus().name())
                .trackingNumber(order.getTrackingNumber())
                .estimatedDelivery(order.getEstimatedDelivery() != null
                        ? order.getEstimatedDelivery().toString() : null)
                .timeline(timeline)
                .build();
    }

    @Transactional
    public void markOrderPaid(Long orderId, String paymentMethod) {
        Order order = findOrder(orderId);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return; // idempotent
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        if (paymentMethod != null) order.setPaymentMethod(paymentMethod);
        if (order.getStatus() == OrderStatus.PAYMENT_PENDING || order.getStatus() == OrderStatus.CREATED) {
            transition(order, OrderStatus.CONFIRMED, "PAYMENT-GATEWAY");
        } else if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.REFUNDED) {
            // Money captured after cancellation - flag for manual refund instead of failing
            recordHistory(order, order.getStatus(),
                    "Payment received after order " + order.getStatus() + " - manual refund required",
                    "PAYMENT-GATEWAY");
        }
        orderRepository.save(order);
        eventPublisher.publishNotification(order.getUserId(), "PAYMENT", "Payment Successful",
                "Payment for order " + order.getOrderNumber() + " was successful.", order.getOrderNumber());
    }

    @Transactional
    public void markOrderPaymentFailed(Long orderId, String reason) {
        Order order = findOrder(orderId);
        order.setPaymentStatus(PaymentStatus.FAILED);
        if (order.getStatus() == OrderStatus.PAYMENT_PENDING || order.getStatus() == OrderStatus.CREATED) {
            transition(order, OrderStatus.PAYMENT_FAILED, "PAYMENT-GATEWAY");
        }
        orderRepository.save(order);
        eventPublisher.publishNotification(order.getUserId(), "PAYMENT", "Payment Failed",
                "Payment for order " + order.getOrderNumber() + " failed. " + (reason != null ? reason : ""),
                order.getOrderNumber());
    }

    @Transactional
    public void markOrderRefunded(Long orderId) {
        Order order = findOrder(orderId);
        order.setPaymentStatus(PaymentStatus.REFUNDED);
        if (order.getStatus() != OrderStatus.CANCELLED && order.getStatus() != OrderStatus.REFUNDED) {
            transition(order, OrderStatus.REFUNDED, "ADMIN");
        }
        orderRepository.save(order);
    }

    // ------------------------------------------------------------------
    // Admin dashboard aggregates (consumed by admin-service via /internal)
    // ------------------------------------------------------------------

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRevenue", orderRepository.sumPaidRevenue());
        stats.put("totalOrders", orderRepository.count());
        stats.put("pendingOrders", orderRepository.countByStatus(OrderStatus.PAYMENT_PENDING)
                + orderRepository.countByStatus(OrderStatus.CONFIRMED)
                + orderRepository.countByStatus(OrderStatus.PROCESSING));
        return stats;
    }

    public Map<String, Object> getRevenueChart(String period) {
        List<Map<String, Object>> data = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = chartFormatter(period);
        for (int i = 11; i >= 0; i--) {
            LocalDateTime[] range = chartRange(period, today, i);
            String label = chartLabel(period, today, i, fmt);
            data.add(Map.of("period", label,
                    "revenue", orderRepository.sumRevenueBetween(range[0], range[1])));
        }
        return Map.of("data", data);
    }

    public Map<String, Object> getOrdersChart(String period) {
        List<Map<String, Object>> data = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = chartFormatter(period);
        for (int i = 11; i >= 0; i--) {
            LocalDateTime[] range = chartRange(period, today, i);
            String label = chartLabel(period, today, i, fmt);
            data.add(Map.of("period", label,
                    "orders", orderRepository.countOrdersBetween(range[0], range[1])));
        }
        return Map.of("data", data);
    }

    public List<OrderResponse> getRecentOrders(int limit) {
        Pageable pageable = PageRequest.of(0, Math.min(Math.max(limit, 1), 50),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return orderRepository.findAll(pageable).getContent().stream()
                .map(this::toResponse)
                .toList();
    }

    public PageResponse<OrderResponse> getCustomerOrders(Long customerId, int page, int limit) {
        return getAdminOrders(null, customerId, null, null, null, page, limit);
    }

    private DateTimeFormatter chartFormatter(String period) {
        return "weekly".equals(period) ? DateTimeFormatter.ofPattern("yyyy-'W'ww")
                : "daily".equals(period) ? DateTimeFormatter.ofPattern("yyyy-MM-dd")
                : DateTimeFormatter.ofPattern("yyyy-MM");
    }

    private LocalDateTime[] chartRange(String period, LocalDate today, int i) {
        if ("weekly".equals(period)) {
            LocalDate weekStart = today.minusWeeks(i).with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
            return new LocalDateTime[]{weekStart.atStartOfDay(), weekStart.plusWeeks(1).atStartOfDay()};
        } else if ("daily".equals(period)) {
            LocalDate day = today.minusDays(i);
            return new LocalDateTime[]{day.atStartOfDay(), day.plusDays(1).atStartOfDay()};
        } else {
            LocalDate monthStart = today.minusMonths(i).withDayOfMonth(1);
            return new LocalDateTime[]{monthStart.atStartOfDay(), monthStart.plusMonths(1).atStartOfDay()};
        }
    }

    private String chartLabel(String period, LocalDate today, int i, DateTimeFormatter fmt) {
        if ("weekly".equals(period)) {
            return today.minusWeeks(i).with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).format(fmt);
        } else if ("daily".equals(period)) {
            return today.minusDays(i).format(fmt);
        } else {
            return today.minusMonths(i).withDayOfMonth(1).format(fmt);
        }
    }

    public Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    public Order findOrderByNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private UserSummary getUser(Long userId) {
        var response = userClient.getUser(userId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ResourceNotFoundException("User not found");
        }
        return response.getData();
    }

    private AddressResponse getAddress(Long addressId) {
        var response = userClient.getAddress(addressId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new BadRequestException("Invalid delivery address");
        }
        return response.getData();
    }

    private Map<Long, ProductSummary> getProducts(List<Long> ids) {
        var response = productClient.getProductsByIds(ids);
        Map<Long, ProductSummary> map = new HashMap<>();
        if (response != null && response.isSuccess() && response.getData() != null) {
            for (ProductSummary p : response.getData()) {
                map.put(p.getId(), p);
            }
        }
        return map;
    }

    private void transition(Order order, OrderStatus newStatus, String changedBy) {
        OrderStatus current = order.getStatus();
        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(current, Set.of());
        if (!allowed.contains(newStatus)) {
            throw new InvalidOrderStateException(
                    "Cannot transition order from " + current + " to " + newStatus);
        }
        order.setStatus(newStatus);
        recordHistory(order, newStatus, "Status changed to " + newStatus, changedBy);
    }

    private void sendStatusEmail(Order order, OrderStatus previous, OrderStatus current) {
        if (current == previous) return;
        switch (current) {
            case SHIPPED -> eventPublisher.publishOrderEmail("SHIPPING", order.getUserId(),
                    order.getCustomerEmail(), order.getOrderNumber(), order.getCustomerName(), order.getTotal());
            case DELIVERED -> eventPublisher.publishOrderEmail("DELIVERY", order.getUserId(),
                    order.getCustomerEmail(), order.getOrderNumber(), order.getCustomerName(), order.getTotal());
            case CANCELLED -> eventPublisher.publishOrderEmail("ORDER_CANCELLED", order.getUserId(),
                    order.getCustomerEmail(), order.getOrderNumber(), order.getCustomerName(), order.getTotal());
            default -> { /* no email for intermediate statuses */ }
        }
    }

    private void recordHistory(Order order, OrderStatus status, String description, String changedBy) {
        historyRepository.save(OrderStatusHistory.builder()
                .order(order)
                .status(status.name())
                .description(description)
                .changedBy(changedBy)
                .build());
    }

    private void restoreInventory(Order order) {
        Map<Long, Integer> qtyByProduct = new LinkedHashMap<>();
        for (OrderItem item : order.getItems()) {
            productClient.incrementStock(item.getProductId(), Map.of("quantity", item.getQuantity()));
            qtyByProduct.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }
        recordInventoryTransactions(order, qtyByProduct, null, "RELEASE",
                "ORDER-CANCEL-" + order.getOrderNumber(), 1);
    }

    /**
     * Records stock transactions in inventory-service (fire-and-forget;
     * failures are logged by the Feign fallback and never break order flow).
     */
    private void recordInventoryTransactions(Order order, Map<Long, Integer> qtyByProduct,
                                             Map<Long, ProductSummary> products,
                                             String type, String referencePrefix, int sign) {
        try {
            List<Map<String, Object>> transactions = new ArrayList<>();
            for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
                Long productId = entry.getKey();
                int qty = entry.getValue();
                ProductSummary product = products != null ? products.get(productId) : null;
                Map<String, Object> tx = new LinkedHashMap<>();
                tx.put("productId", productId);
                tx.put("productName", product != null ? product.getName() : null);
                tx.put("sku", product != null ? product.getSku() : null);
                tx.put("orderId", order.getId());
                tx.put("orderNumber", order.getOrderNumber());
                tx.put("type", type);
                tx.put("quantity", sign * qty);
                tx.put("reference", referencePrefix);
                transactions.add(tx);
            }
            inventoryClient.recordTransactions(transactions);
        } catch (Exception e) {
            log.warn("Failed to record inventory transactions for order {}: {}",
                    order.getOrderNumber(), e.getMessage());
        }
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String random = String.format("%06d", new Random().nextInt(999999));
        return "ORD-" + datePart + "-" + random;
    }

    private OrderStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return OrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid order status: " + status);
        }
    }

    public OrderResponse toResponse(Order o) {
        List<OrderItemResponse> items = o.getItems().stream()
                .map(i -> OrderItemResponse.builder()
                        .id(i.getId())
                        .productId(i.getProductId())
                        .productName(i.getProductName())
                        .sku(i.getSku())
                        .price(i.getPrice())
                        .quantity(i.getQuantity())
                        .total(i.getTotal())
                        .build())
                .toList();
        return OrderResponse.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .userId(o.getUserId())
                .customerName(o.getCustomerName())
                .customerEmail(o.getCustomerEmail())
                .items(items)
                .subtotal(o.getSubtotal())
                .discount(o.getDiscount())
                .shipping(o.getShipping())
                .tax(o.getTax())
                .total(o.getTotal())
                .status(o.getStatus().name())
                .paymentMethod(o.getPaymentMethod())
                .paymentStatus(o.getPaymentStatus().name())
                .couponCode(o.getCouponCode())
                .fullName(o.getFullName())
                .mobile(o.getMobile())
                .addressLine1(o.getAddressLine1())
                .addressLine2(o.getAddressLine2())
                .city(o.getCity())
                .state(o.getState())
                .postalCode(o.getPostalCode())
                .country(o.getCountry())
                .trackingNumber(o.getTrackingNumber())
                .estimatedDelivery(o.getEstimatedDelivery() != null ? o.getEstimatedDelivery().toString() : null)
                .notes(o.getNotes())
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .build();
    }
}
