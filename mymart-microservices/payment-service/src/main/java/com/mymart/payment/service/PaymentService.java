package com.mymart.payment.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ForbiddenException;
import com.mymart.common.exception.PaymentException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.payment.client.OrderClient;
import com.mymart.payment.client.dto.OrderSummary;
import com.mymart.payment.dto.*;
import com.mymart.payment.entity.Payment;
import com.mymart.payment.entity.PaymentRefund;
import com.mymart.payment.entity.RefundStatus;
import com.mymart.payment.event.PaymentEventPublisher;
import com.mymart.payment.gateway.PaymentGateway;
import com.mymart.payment.repository.PaymentRefundRepository;
import com.mymart.payment.repository.PaymentRepository;
import com.mymart.payment.service.PaymentGatewaySettingsService.RazorpayConfig;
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
    private final PaymentRefundRepository refundRepository;
    private final PaymentGatewaySettingsService gatewaySettingsService;
    private final OrderClient orderClient;
    private final PaymentEventPublisher eventPublisher;
    private final Map<String, PaymentGateway> gateways;
    private final String defaultGateway;
    private final String currency;

    public PaymentService(PaymentRepository paymentRepository,
                          PaymentRefundRepository refundRepository,
                          PaymentGatewaySettingsService gatewaySettingsService,
                          OrderClient orderClient,
                          PaymentEventPublisher eventPublisher,
                          List<PaymentGateway> gatewayList,
                          @Value("${app.payment.default-gateway:sandbox}") String defaultGateway,
                          @Value("${app.payment.currency:INR}") String currency) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.gatewaySettingsService = gatewaySettingsService;
        this.orderClient = orderClient;
        this.eventPublisher = eventPublisher;
        this.gateways = gatewayList.stream()
                .collect(Collectors.toMap(g -> g.getName().toUpperCase(), Function.identity()));
        this.defaultGateway = defaultGateway.toUpperCase();
        this.currency = currency;
    }

    @Transactional
    public InitiatePaymentResponse createPayment(CreatePaymentRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        OrderSummary order = getOrder(request.getOrderId());

        if (!order.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this order");
        }
        if ("PAID".equals(order.getPaymentStatus())) {
            throw new BadRequestException("Order is already paid");
        }
        if (paymentRepository.existsByOrderIdAndStatus(order.getId(),
                com.mymart.payment.entity.PaymentStatus.SUCCESS)) {
            throw new BadRequestException("A successful payment already exists for this order");
        }

        PaymentGateway gateway = resolveGateway(request.getGateway());

        if (!gateway.isEnabled()) {
            throw new BadRequestException("Payment gateway " + gateway.getName() + " is currently disabled");
        }
        validateAmountLimits(gateway, order.getTotal());

        // Idempotency: reuse an existing pending payment for this order+gateway
        var existingPending = paymentRepository
                .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(order.getId(),
                        com.mymart.payment.entity.PaymentStatus.PENDING);
        if (existingPending.isPresent()
                && existingPending.get().getGateway().equalsIgnoreCase(gateway.getName())
                && existingPending.get().getGatewayOrderId() != null) {
            Payment pending = existingPending.get();
            log.info("Reusing pending payment {} for order {}", pending.getPaymentNumber(), order.getOrderNumber());
            return InitiatePaymentResponse.builder()
                    .paymentId(pending.getId())
                    .paymentNumber(pending.getPaymentNumber())
                    .gateway(pending.getGateway())
                    .gatewayOrderId(pending.getGatewayOrderId())
                    .paymentUrl(null)
                    .keyId(gateway.getPublicKeyId())
                    .currency(pending.getCurrency())
                    .status(pending.getStatus().name())
                    .orderNumber(order.getOrderNumber())
                    .build();
        }

        PaymentGateway.GatewayOrderResult gatewayOrder = gateway.createOrder(
                new PaymentGateway.GatewayOrderRequest(
                        order.getOrderNumber(), order.getTotal(), currency,
                        order.getCustomerEmail(), order.getCustomerName(), "Order " + order.getOrderNumber()));

        Payment payment = Payment.builder()
                .paymentNumber(generatePaymentNumber())
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(userId)
                .customerName(order.getCustomerName())
                .customerEmail(order.getCustomerEmail())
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
                .currency(currency)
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
            markOrderPaymentFailed(payment.getOrderId(), "Payment verification failed");
            eventPublisher.publishPaymentEmail("PAYMENT_FAILED", payment.getUserId(), payment.getCustomerEmail(),
                    payment.getOrderNumber(), payment.getCustomerName(), payment.getAmount());
            throw new PaymentException("Payment signature verification failed");
        }

        payment.setStatus(com.mymart.payment.entity.PaymentStatus.SUCCESS);
        payment.setGatewayPaymentId(gatewayPaymentId);
        payment.setSignature(request.getSignature());
        payment.setSignatureVerified(true);
        if (request.getPaymentMethod() != null) {
            payment.setMethod(request.getPaymentMethod());
        }
        paymentRepository.save(payment);

        markOrderPaid(payment.getOrderId(), payment.getMethod());

        eventPublisher.publishNotification(payment.getUserId(), "PAYMENT", "Payment Successful",
                "Payment of " + payment.getAmount() + " for order "
                        + payment.getOrderNumber() + " was successful.",
                payment.getOrderNumber());
        eventPublisher.publishPaymentEmail("PAYMENT_CONFIRMATION", payment.getUserId(), payment.getCustomerEmail(),
                payment.getOrderNumber(), payment.getCustomerName(), payment.getAmount());

        return toResponse(payment);
    }

    @Transactional
    public PaymentResponse refund(RefundRequest request) {
        if (request.getPaymentId() == null) {
            throw new BadRequestException("Payment ID is required");
        }
        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        Long userId = SecurityUtils.getCurrentUserId();
        if (!payment.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this payment");
        }
        if (payment.getStatus() != com.mymart.payment.entity.PaymentStatus.SUCCESS
                && payment.getStatus() != com.mymart.payment.entity.PaymentStatus.PARTIALLY_REFUNDED) {
            throw new BadRequestException("Only successful payments can be refunded");
        }

        BigDecimal remaining = payment.getAmount().subtract(payment.getRefundAmount());
        BigDecimal refundAmount = request.getAmount() != null
                ? request.getAmount() : remaining;
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0
                || refundAmount.compareTo(remaining) > 0) {
            throw new BadRequestException("Invalid refund amount. Remaining refundable: " + remaining);
        }

        PaymentGateway gateway = resolveGateway(payment.getGateway());
        PaymentGateway.GatewayRefundResult result = gateway.refund(
                new PaymentGateway.GatewayRefundRequest(
                        payment.getGatewayPaymentId(), refundAmount, request.getReason()));

        refundRepository.save(PaymentRefund.builder()
                .paymentId(payment.getId())
                .razorpayRefundId(result.refundId())
                .refundAmount(refundAmount)
                .refundStatus("processed".equalsIgnoreCase(result.status())
                        ? RefundStatus.PROCESSED : RefundStatus.PENDING)
                .refundReason(request.getReason())
                .build());

        payment.setRefundAmount(payment.getRefundAmount().add(refundAmount));
        payment.setRefundId(result.refundId());
        if (payment.getRefundAmount().compareTo(payment.getAmount()) >= 0) {
            payment.setStatus(com.mymart.payment.entity.PaymentStatus.REFUNDED);
            markOrderRefunded(payment.getOrderId());
        } else {
            payment.setStatus(com.mymart.payment.entity.PaymentStatus.PARTIALLY_REFUNDED);
        }
        paymentRepository.save(payment);

        eventPublisher.publishNotification(payment.getUserId(), "PAYMENT", "Refund Processed",
                "A refund of " + refundAmount + " for order "
                        + payment.getOrderNumber() + " has been processed.",
                payment.getOrderNumber());

        return toResponse(payment);
    }

    public PaymentResponse getPayment(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        Long userId = SecurityUtils.getCurrentUserId();
        if (!payment.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this payment");
        }
        return toResponse(payment);
    }

    public List<PaymentResponse> getPaymentsByOrder(Long orderId) {
        OrderSummary order = getOrder(orderId);
        Long userId = SecurityUtils.getCurrentUserId();
        if (!order.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have access to this order");
        }
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(this::toResponse).toList();
    }

    public List<PaymentResponse> getMyTransactions() {
        Long userId = SecurityUtils.getCurrentUserId();
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse).toList();
    }

    /** Public checkout configuration: enabled gateway, key id, currency, methods. */
    public Map<String, Object> getGatewayConfig() {
        RazorpayConfig cfg = gatewaySettingsService.getEffectiveConfig();
        PaymentGateway razorpay = gateways.get("RAZORPAY");
        boolean razorpayEnabled = razorpay != null && razorpay.isEnabled() && cfg.isConfigured();
        Map<String, Object> config = new java.util.LinkedHashMap<>();
        config.put("razorpayEnabled", razorpayEnabled);
        config.put("keyId", razorpayEnabled ? cfg.keyId() : null);
        config.put("currency", cfg.currency());
        config.put("environment", cfg.environment());
        config.put("codEnabled", cfg.enableCod());
        config.put("paymentDescription", cfg.paymentDescription());
        config.put("methods", getPaymentMethods());
        return config;
    }

    public List<Map<String, Object>> getPaymentMethods() {
        RazorpayConfig cfg = gatewaySettingsService.getEffectiveConfig();
        boolean razorpayEnabled = gateways.get("RAZORPAY") != null
                && gateways.get("RAZORPAY").isEnabled() && cfg.isConfigured();
        List<Map<String, Object>> methods = new java.util.ArrayList<>();
        if (razorpayEnabled) {
            if (cfg.enableUpi()) methods.add(Map.of("id", "UPI", "name", "UPI", "description", "Pay using UPI apps", "enabled", true));
            if (cfg.enableCards()) {
                methods.add(Map.of("id", "CREDIT_CARD", "name", "Credit Card", "description", "Visa, Mastercard, RuPay", "enabled", true));
                methods.add(Map.of("id", "DEBIT_CARD", "name", "Debit Card", "description", "All major debit cards", "enabled", true));
            }
            if (cfg.enableNetbanking()) methods.add(Map.of("id", "NET_BANKING", "name", "Net Banking", "description", "All major banks", "enabled", true));
            if (cfg.enableWallets()) methods.add(Map.of("id", "WALLET", "name", "Wallet", "description", "Paytm, PhonePe, Amazon Pay", "enabled", true));
        }
        if (cfg.enableCod()) {
            methods.add(Map.of("id", "COD", "name", "Cash on Delivery", "description", "Pay when your order arrives", "enabled", true));
        }
        return methods;
    }

    private void validateAmountLimits(PaymentGateway gateway, BigDecimal amount) {
        if (!"RAZORPAY".equalsIgnoreCase(gateway.getName())) {
            return;
        }
        RazorpayConfig cfg = gatewaySettingsService.getEffectiveConfig();
        if (cfg.minAmount() != null && amount.compareTo(cfg.minAmount()) < 0) {
            throw new BadRequestException("Amount is below the minimum transaction amount of " + cfg.minAmount());
        }
        if (cfg.maxAmount() != null && amount.compareTo(cfg.maxAmount()) > 0) {
            throw new BadRequestException("Amount exceeds the maximum transaction amount of " + cfg.maxAmount());
        }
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
        String gatewayName;
        if (name == null || name.isBlank()) {
            PaymentGateway razorpay = gateways.get("RAZORPAY");
            gatewayName = (razorpay != null && razorpay.isEnabled())
                    ? "RAZORPAY" : defaultGateway;
        } else {
            gatewayName = name.toUpperCase();
        }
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

    private OrderSummary getOrder(Long orderId) {
        var response = orderClient.getOrder(orderId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ResourceNotFoundException("Order not found");
        }
        return response.getData();
    }

    private void markOrderPaid(Long orderId, String paymentMethod) {
        try {
            orderClient.markOrderPaid(orderId, paymentMethod != null
                    ? Map.of("paymentMethod", paymentMethod) : Map.of());
        } catch (Exception e) {
            log.error("Failed to mark order {} as paid: {}", orderId, e.getMessage());
        }
    }

    private void markOrderPaymentFailed(Long orderId, String reason) {
        try {
            orderClient.markOrderPaymentFailed(orderId,
                    reason != null ? Map.of("reason", reason) : Map.of());
        } catch (Exception e) {
            log.error("Failed to mark order {} payment failed: {}", orderId, e.getMessage());
        }
    }

    private void markOrderRefunded(Long orderId) {
        try {
            orderClient.markOrderRefunded(orderId);
        } catch (Exception e) {
            log.error("Failed to mark order {} as refunded: {}", orderId, e.getMessage());
        }
    }

    public PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .paymentNumber(p.getPaymentNumber())
                .orderId(p.getOrderId())
                .orderNumber(p.getOrderNumber())
                .gateway(p.getGateway())
                .gatewayOrderId(p.getGatewayOrderId())
                .gatewayPaymentId(p.getGatewayPaymentId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .status(p.getStatus().name())
                .method(p.getMethod())
                .signatureVerified(p.isSignatureVerified())
                .customerName(p.getCustomerName())
                .refundAmount(p.getRefundAmount())
                .refundId(p.getRefundId())
                .failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
