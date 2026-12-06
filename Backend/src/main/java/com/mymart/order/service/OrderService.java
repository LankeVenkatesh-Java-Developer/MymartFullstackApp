package com.mymart.order.service;

import com.mymart.address.entity.Address;
import com.mymart.address.repository.AddressRepository;
import com.mymart.cart.entity.Coupon;
import com.mymart.cart.service.CartService;
import com.mymart.common.constants.AppConstants;
import com.mymart.common.exception.*;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.email.service.EmailService;
import com.mymart.notification.service.NotificationService;
import com.mymart.order.dto.*;
import com.mymart.order.entity.*;
import com.mymart.order.repository.*;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.user.entity.User;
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
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final InventoryTransactionRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final CartService cartService;
    private final NotificationService notificationService;
    private final EmailService emailService;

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
        User user = SecurityUtils.getCurrentUser();

        Address address = addressRepository.findByIdAndUser_Id(request.getAddressId(), user.getId())
                .orElseThrow(() -> new BadRequestException("Invalid delivery address"));

        // Aggregate quantities per product
        Map<Long, Integer> qtyByProduct = new LinkedHashMap<>();
        for (OrderItemRequest item : request.getItems()) {
            qtyByProduct.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }

        // Load products and validate stock
        List<Product> products = new ArrayList<>();
        for (Long productId : qtyByProduct.keySet()) {
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new BadRequestException("Product not found: " + productId));
            if (!"ACTIVE".equals(product.getStatus())) {
                throw new BadRequestException("Product is not available: " + product.getName());
            }
            int requested = qtyByProduct.get(productId);
            if (product.getStockQuantity() < requested) {
                throw new InsufficientStockException(
                        "Insufficient stock for " + product.getName() + ". Available: " + product.getStockQuantity());
            }
            products.add(product);
        }

        // Calculate totals from DB prices - never trust client amounts
        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            int qty = qtyByProduct.get(p.getId());
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            orderItems.add(OrderItem.builder()
                    .product(p)
                    .productName(p.getName())
                    .sku(p.getSku())
                    .price(p.getPrice())
                    .quantity(qty)
                    .total(lineTotal)
                    .build());
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);

        // Coupon
        Coupon coupon = cartService.validateCouponForOrder(request.getCouponCode(), subtotal);
        BigDecimal discount = cartService.calculateDiscount(coupon, subtotal);
        BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(AppConstants.FREE_SHIPPING_THRESHOLD)) >= 0
                ? BigDecimal.ZERO : BigDecimal.valueOf(AppConstants.SHIPPING_FEE);
        BigDecimal tax = subtotal.subtract(discount)
                .multiply(BigDecimal.valueOf(AppConstants.TAX_RATE))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.subtract(discount).add(shipping).add(tax).setScale(2, RoundingMode.HALF_UP);

        // Reserve inventory atomically
        List<InventoryTransaction> reservations = new ArrayList<>();
        for (Product p : products) {
            int qty = qtyByProduct.get(p.getId());
            int updated = productRepository.decrementStock(p.getId(), qty);
            if (updated == 0) {
                throw new InsufficientStockException("Insufficient stock for " + p.getName());
            }
            reservations.add(InventoryTransaction.builder()
                    .product(p)
                    .type(InventoryTransactionType.RESERVATION)
                    .quantity(-qty)
                    .reference("ORDER-RESERVE")
                    .build());
        }

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .user(user)
                .address(address)
                .fullName(address.getFullName())
                .mobile(address.getMobile())
                .addressLine1(address.getAddressLine1())
                .addressLine2(address.getAddressLine2())
                .city(address.getCity())
                .state(address.getState())
                .postalCode(address.getPostalCode())
                .country(address.getCountry())
                .subtotal(subtotal)
                .discount(discount)
                .shipping(shipping)
                .tax(tax)
                .total(total)
                .status(OrderStatus.PAYMENT_PENDING)
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(PaymentStatus.PENDING)
                .couponCode(coupon != null ? coupon.getCode() : null)
                .notes(request.getNotes())
                .estimatedDelivery(LocalDate.now().plusDays(5))
                .build();

        orderItems.forEach(order::addItem);
        Order savedOrder = orderRepository.save(order);

        reservations.forEach(t -> t.setOrder(savedOrder));
        inventoryRepository.saveAll(reservations);

        recordHistory(order, OrderStatus.PAYMENT_PENDING, "Order created, awaiting payment", user.getEmail());

        if (coupon != null) {
            coupon.setUsedCount(coupon.getUsedCount() + 1);
        }

        notificationService.createNotification(user.getId(), "ORDER", "Order Created",
                "Your order " + order.getOrderNumber() + " has been created successfully.",
                order.getOrderNumber());

        emailService.sendOrderConfirmation(savedOrder);
        emailService.sendAdminNewOrderNotification(savedOrder);

        log.info("Order {} created for user {}", order.getOrderNumber(), user.getId());
        return toResponse(order);
    }

    public PageResponse<OrderResponse> getMyOrders(String status, int page, int limit) {
        Long userId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        OrderStatus statusEnum = parseStatus(status);
        Page<Order> result = statusEnum != null
                ? orderRepository.findByUser_IdAndStatusOrderByCreatedAtDesc(userId, statusEnum, pageable)
                : orderRepository.findByUser_IdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public OrderResponse getOrderById(Long id) {
        Order order = findOrder(id);
        Long userId = SecurityUtils.getCurrentUserId();
        boolean isAdmin = SecurityUtils.isAdmin();
        if (!isAdmin && !order.getUser().getId().equals(userId)) {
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
        transition(order, newStatus, isAdmin ? "ADMIN" : SecurityUtils.getCurrentUser().getEmail());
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
        if (!isAdmin && !order.getUser().getId().equals(userId)) {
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
        transition(order, OrderStatus.CANCELLED, isAdmin ? "ADMIN" : order.getUser().getEmail());
        if (reason != null && !reason.isBlank()) {
            order.setNotes((order.getNotes() != null ? order.getNotes() + " | " : "") + "Cancel reason: " + reason);
        }
        restoreInventory(order);
        orderRepository.save(order);

        notificationService.createNotification(order.getUser().getId(), "ORDER", "Order Cancelled",
                "Your order " + order.getOrderNumber() + " has been cancelled.", order.getOrderNumber());
        emailService.sendOrderCancelled(order, reason);
        return toResponse(order);
    }

    public OrderTrackingResponse getTracking(Long id) {
        Order order = findOrder(id);
        Long userId = SecurityUtils.getCurrentUserId();
        if (!SecurityUtils.isAdmin() && !order.getUser().getId().equals(userId)) {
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
        transition(order, OrderStatus.CONFIRMED, "PAYMENT-GATEWAY");
        orderRepository.save(order);
        notificationService.createNotification(order.getUser().getId(), "PAYMENT", "Payment Successful",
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
        notificationService.createNotification(order.getUser().getId(), "PAYMENT", "Payment Failed",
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

    public Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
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
            case SHIPPED -> emailService.sendShippingNotification(order);
            case DELIVERED -> emailService.sendDeliveryConfirmation(order);
            case CANCELLED -> emailService.sendOrderCancelled(order, null);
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
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            productRepository.incrementStock(product.getId(), item.getQuantity());
            inventoryRepository.save(InventoryTransaction.builder()
                    .product(product)
                    .order(order)
                    .type(InventoryTransactionType.RELEASE)
                    .quantity(item.getQuantity())
                    .reference("ORDER-CANCEL-" + order.getOrderNumber())
                    .build());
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
                        .productId(i.getProduct() != null ? i.getProduct().getId() : null)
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
                .userId(o.getUser() != null ? o.getUser().getId() : null)
                .customerName(o.getUser() != null ? o.getUser().getFullName() : null)
                .customerEmail(o.getUser() != null ? o.getUser().getEmail() : null)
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
