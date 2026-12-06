package com.mymart.payment.service;

import com.mymart.common.exception.*;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.email.service.EmailService;
import com.mymart.notification.service.NotificationService;
import com.mymart.order.entity.Order;
import com.mymart.order.entity.OrderStatus;
import com.mymart.order.entity.PaymentStatus;
import com.mymart.order.service.OrderService;
import com.mymart.payment.dto.*;
import com.mymart.payment.entity.Payment;
import com.mymart.payment.gateway.PaymentGateway;
import com.mymart.payment.repository.PaymentRepository;
import com.mymart.user.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderService orderService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final Map<String, PaymentGateway> gateways;
    private final String defaultGateway;
    private final String currency;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderService orderService,
                          NotificationService notificationService,
                          EmailService emailService,
                          List<PaymentGateway> gatewayList,
                          @Value("${app.payment.default-gateway:sandbox}") String defaultGateway,
                          @Value("${app.payment.currency:INR}") String currency) {
        this.paymentRepository = paymentRepository;
        this.orderService = orderService;
        this.notificationService = notificationService;
        this.emailService = emailService;
        this.gateways = gatewayList.stream()
                .collect(Collectors.toMap(g -> g.getName().toUpperCase(), Function.identity()));
        this.defaultGateway = defaultGateway.toUpperCase();
        this.currency = currency;
    }

    @Transactional
    public InitiatePaymentResponse createPayment(CreatePaymentRequest request) {
        User user = SecurityUtils.getCurrentUser();
        Order order = orderService.findOrder(request.getOrderId());

        if (!order.getUser().getId().equals(user.getId()) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this order");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("Order is already paid");
        }
        if (paymentRepository.existsByOrder_IdAndStatus(order.getId(),
                com.mymart.payment.entity.PaymentStatus.SUCCESS)) {
            throw new BadRequestException("A successful payment already exists for this order");
        }

        PaymentGateway gateway = resolveGateway(request.getGateway());

        PaymentGateway.GatewayOrderResult gatewayOrder = gateway.createOrder(
                new PaymentGateway.GatewayOrderRequest(
                        order.getOrderNumber(), order.getTotal(), currency,
                        user.getEmail(), user.getFullName(), "Order " + order.getOrderNumber()));

        Payment payment = Payment.builder()
                .paymentNumber(generatePaymentNumber())
                .order(order)
                .user(user)
                .gateway(gateway.getName())
                .gatewayOrderId(gatewayOrder.gatewayOrderId())
                .amount(order.getTotal())
                .currency(currency)
                .status(com.mymart.payment.entity.PaymentStatus.PENDING)
                .method(request.getPaymentMethod())
                .build();
        payment = paymentRepository.save(payment);

        log.info("Payment {} initiated for order {} via {}", payment.getPaymentNumber(),
                order.getOrderNumber(), gateway.getName());

        return InitiatePaymentResponse.builder()
                .paymentId(payment.getId())
                .paymentNumber(payment.getPaymentNumber())
                .gateway(gateway.getName())
                .gatewayOrderId(gatewayOrder.gatewayOrderId())
                .paymentUrl(gatewayOrder.paymentUrl())
                .keyId(gatewayOrder.keyId())
                .status(payment.getStatus().name())
                .orderNumber(order.getOrderNumber())
                .build();
    }

    @Transactional
    public PaymentResponse verifyPayment(VerifyPaymentRequest request) {
        Payment payment = findPayment(request);
        PaymentGateway gateway = resolveGateway(payment.getGateway());

        if (payment.getStatus() == com.mymart.payment.entity.PaymentStatus.SUCCESS) {
            return toResponse(payment); // idempotent - already processed
        }
        if (payment.getStatus() != com.mymart.payment.entity.PaymentStatus.PENDING) {
            throw new BadRequestException("Payment is not in a verifiable state: " + payment.getStatus());
        }

        String gatewayOrderId = request.getGatewayOrderId() != null
                ? request.getGatewayOrderId() : payment.getGatewayOrderId();
        String gatewayPaymentId = request.getGatewayPaymentId() != null
                ? request.getGatewayPaymentId() : "sandbox_pay_" + payment.getId();

        boolean verified = gateway.verifyPayment(new PaymentGateway.GatewayVerificationRequest(
                gatewayOrderId, gatewayPaymentId, request.getSignature(), request.getPaymentMethod()));

        if (!verified) {
            payment.setStatus(com.mymart.payment.entity.PaymentStatus.FAILED);
            payment.setFailureReason("Signature verification failed");
            paymentRepository.save(payment);
            orderService.markOrderPaymentFailed(payment.getOrder().getId(), "Payment verification failed");
            emailService.sendPaymentFailed(payment.getOrder(), "Payment signature verification failed");
            throw new PaymentException("Payment signature verification failed");
        }

        payment.setStatus(com.mymart.payment.entity.PaymentStatus.SUCCESS);
        payment.setGatewayPaymentId(gatewayPaymentId);
        payment.setSignature(request.getSignature());
        if (request.getPaymentMethod() != null) {
            payment.setMethod(request.getPaymentMethod());
        }
        paymentRepository.save(payment);

        orderService.markOrderPaid(payment.getOrder().getId(), payment.getMethod());

        notificationService.createNotification(payment.getUser().getId(), "PAYMENT", "Payment Successful",
                "Payment of " + payment.getAmount() + " for order "
                        + payment.getOrder().getOrderNumber() + " was successful.",
                payment.getOrder().getOrderNumber());

        emailService.sendPaymentConfirmation(payment.getOrder(), payment);

        return toResponse(payment);
    }

    @Transactional
    public PaymentResponse refund(RefundRequest request) {
        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        User user = SecurityUtils.getCurrentUser();
        if (!payment.getUser().getId().equals(user.getId()) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this payment");
        }
        if (payment.getStatus() != com.mymart.payment.entity.PaymentStatus.SUCCESS) {
            throw new BadRequestException("Only successful payments can be refunded");
        }

        BigDecimal refundAmount = request.getAmount() != null
                ? request.getAmount() : payment.getAmount().subtract(payment.getRefundAmount());
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0
                || refundAmount.compareTo(payment.getAmount().subtract(payment.getRefundAmount())) > 0) {
            throw new BadRequestException("Invalid refund amount");
        }

        PaymentGateway gateway = resolveGateway(payment.getGateway());
        PaymentGateway.GatewayRefundResult result = gateway.refund(
                new PaymentGateway.GatewayRefundRequest(
                        payment.getGatewayPaymentId(), refundAmount, request.getReason()));

        payment.setRefundAmount(payment.getRefundAmount().add(refundAmount));
        payment.setRefundId(result.refundId());
        if (payment.getRefundAmount().compareTo(payment.getAmount()) >= 0) {
            payment.setStatus(com.mymart.payment.entity.PaymentStatus.REFUNDED);
            orderService.markOrderRefunded(payment.getOrder().getId());
        }
        paymentRepository.save(payment);

        notificationService.createNotification(payment.getUser().getId(), "PAYMENT", "Refund Processed",
                "A refund of " + refundAmount + " for order "
                        + payment.getOrder().getOrderNumber() + " has been processed.",
                payment.getOrder().getOrderNumber());

        return toResponse(payment);
    }

    public PaymentResponse getPayment(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        User user = SecurityUtils.getCurrentUser();
        if (!payment.getUser().getId().equals(user.getId()) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this payment");
        }
        return toResponse(payment);
    }

    public List<PaymentResponse> getPaymentsByOrder(Long orderId) {
        Order order = orderService.findOrder(orderId);
        User user = SecurityUtils.getCurrentUser();
        if (!order.getUser().getId().equals(user.getId()) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this order");
        }
        return paymentRepository.findByOrder_IdOrderByCreatedAtDesc(orderId).stream()
                .map(this::toResponse).toList();
    }

    public List<Map<String, Object>> getPaymentMethods() {
        return List.of(
                Map.of("id", "UPI", "name", "UPI", "description", "Pay using UPI apps", "enabled", true),
                Map.of("id", "CREDIT_CARD", "name", "Credit Card", "description", "Visa, Mastercard, RuPay", "enabled", true),
                Map.of("id", "DEBIT_CARD", "name", "Debit Card", "description", "All major debit cards", "enabled", true),
                Map.of("id", "NET_BANKING", "name", "Net Banking", "description", "All major banks", "enabled", true),
                Map.of("id", "WALLET", "name", "Wallet", "description", "Paytm, PhonePe, Amazon Pay", "enabled", true)
        );
    }

    private Payment findPayment(VerifyPaymentRequest request) {
        if (request.getPaymentId() != null) {
            return paymentRepository.findById(request.getPaymentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        }
        if (request.getGatewayOrderId() != null) {
            return paymentRepository.findByGatewayOrderId(request.getGatewayOrderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Payment not found for gateway order"));
        }
        throw new BadRequestException("paymentId or gatewayOrderId is required");
    }

    private PaymentGateway resolveGateway(String name) {
        String gatewayName = (name == null || name.isBlank()) ? defaultGateway : name.toUpperCase();
        PaymentGateway gateway = gateways.get(gatewayName);
        if (gateway == null) {
            throw new BadRequestException("Unsupported payment gateway: " + name
                    + ". Available: " + gateways.keySet());
        }
        return gateway;
    }

    private String generatePaymentNumber() {
        return "PAY-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                + "-" + String.format("%04d", (int) (Math.random() * 10000));
    }

    public PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .paymentNumber(p.getPaymentNumber())
                .orderId(p.getOrder() != null ? p.getOrder().getId() : null)
                .orderNumber(p.getOrder() != null ? p.getOrder().getOrderNumber() : null)
                .gateway(p.getGateway())
                .gatewayOrderId(p.getGatewayOrderId())
                .gatewayPaymentId(p.getGatewayPaymentId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .status(p.getStatus().name())
                .method(p.getMethod())
                .refundAmount(p.getRefundAmount())
                .refundId(p.getRefundId())
                .failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
