package com.mymart.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.payment.client.OrderClient;
import com.mymart.payment.entity.Payment;
import com.mymart.payment.entity.PaymentRefund;
import com.mymart.payment.entity.PaymentWebhookEvent;
import com.mymart.payment.entity.RefundStatus;
import com.mymart.payment.gateway.PaymentGateway;
import com.mymart.payment.repository.PaymentRefundRepository;
import com.mymart.payment.repository.PaymentRepository;
import com.mymart.payment.repository.PaymentWebhookEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Handles Razorpay webhook events. Processing is idempotent: each event is
 * deduplicated by a unique event id stored in payment_webhook_events.
 * Order status updates are delegated to order-service via Feign.
 */
@Slf4j
@Service
public class PaymentWebhookService {

    private final PaymentWebhookEventRepository eventRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentRefundRepository refundRepository;
    private final OrderClient orderClient;
    private final Map<String, PaymentGateway> gateways;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PaymentWebhookService(PaymentWebhookEventRepository eventRepository,
                                 PaymentRepository paymentRepository,
                                 PaymentRefundRepository refundRepository,
                                 OrderClient orderClient,
                                 java.util.List<PaymentGateway> gatewayList) {
        this.eventRepository = eventRepository;
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.orderClient = orderClient;
        this.gateways = gatewayList.stream()
                .collect(Collectors.toMap(g -> g.getName().toUpperCase(), Function.identity()));
    }

    /**
     * @return true if the event was accepted (new or already processed), false if rejected
     */
    @Transactional
    public boolean handleRazorpayWebhook(String payload, String signatureHeader, String eventIdHeader) {
        PaymentGateway gateway = gateways.get("RAZORPAY");
        if (gateway == null || !gateway.verifyWebhookSignature(payload, signatureHeader)) {
            log.warn("Razorpay webhook signature verification failed");
            return false;
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(payload);
        } catch (Exception e) {
            log.warn("Failed to parse Razorpay webhook payload: {}", e.getMessage());
            return false;
        }

        String eventType = root.path("event").asText("unknown");
        String eventId = (eventIdHeader != null && !eventIdHeader.isBlank())
                ? eventIdHeader
                : sha256(payload);

        // Idempotency: skip already-seen events
        if (eventRepository.existsByEventId(eventId)) {
            log.info("Duplicate Razorpay webhook event {} ({}), skipping", eventId, eventType);
            return true;
        }

        PaymentWebhookEvent event = PaymentWebhookEvent.builder()
                .eventId(eventId)
                .eventType(eventType)
                .payload(payload)
                .processingStatus("PROCESSING")
                .build();
        event = eventRepository.save(event);

        try {
            processEvent(eventType, root);
            event.setProcessingStatus("PROCESSED");
            event.setProcessedAt(LocalDateTime.now());
        } catch (Exception e) {
            log.error("Failed to process Razorpay webhook {} ({}): {}", eventId, eventType, e.getMessage(), e);
            event.setProcessingStatus("FAILED");
            event.setErrorMessage(e.getMessage());
        }
        eventRepository.save(event);
        return true;
    }

    private void processEvent(String eventType, JsonNode root) {
        switch (eventType) {
            case "payment.captured" -> handlePaymentCaptured(root);
            case "payment.failed" -> handlePaymentFailed(root);
            case "order.paid" -> handleOrderPaid(root);
            case "refund.created", "refund.processed" -> handleRefundUpdated(root, RefundStatus.PROCESSED);
            case "refund.failed" -> handleRefundUpdated(root, RefundStatus.FAILED);
            default -> log.info("Ignoring Razorpay webhook event type: {}", eventType);
        }
    }

    private void handlePaymentCaptured(JsonNode root) {
        String paymentId = extractPaymentId(root);
        if (paymentId == null) return;
        paymentRepository.findByGatewayPaymentId(paymentId).ifPresentOrElse(payment -> {
            if (payment.getStatus() == com.mymart.payment.entity.PaymentStatus.SUCCESS) {
                return; // already processed
            }
            payment.setStatus(com.mymart.payment.entity.PaymentStatus.SUCCESS);
            payment.setSignatureVerified(true);
            paymentRepository.save(payment);
            markOrderPaid(payment.getOrderId(), payment.getMethod());
            log.info("Webhook: payment {} captured for order {}", paymentId, payment.getOrderNumber());
        }, () -> log.warn("Webhook: no payment found for razorpay_payment_id {}", paymentId));
    }

    private void handlePaymentFailed(JsonNode root) {
        String paymentId = extractPaymentId(root);
        if (paymentId == null) return;
        paymentRepository.findByGatewayPaymentId(paymentId).ifPresentOrElse(payment -> {
            if (payment.getStatus() == com.mymart.payment.entity.PaymentStatus.SUCCESS) {
                return;
            }
            payment.setStatus(com.mymart.payment.entity.PaymentStatus.FAILED);
            JsonNode error = root.path("payload").path("payment").path("entity").path("error_description");
            if (!error.isMissingNode() && !error.asText().isBlank()) {
                payment.setFailureReason(error.asText());
            }
            paymentRepository.save(payment);
            markOrderPaymentFailed(payment.getOrderId(), payment.getFailureReason());
            log.info("Webhook: payment {} failed for order {}", paymentId, payment.getOrderNumber());
        }, () -> log.warn("Webhook: no payment found for razorpay_payment_id {}", paymentId));
    }

    private void handleOrderPaid(JsonNode root) {
        JsonNode payments = root.path("payload").path("order").path("entity").path("payments");
        if (payments.isArray()) {
            for (JsonNode p : payments) {
                String paymentId = p.path("payment_id").asText(null);
                if (paymentId != null) {
                    handlePaymentCapturedById(paymentId);
                }
            }
        }
    }

    private void handlePaymentCapturedById(String paymentId) {
        paymentRepository.findByGatewayPaymentId(paymentId).ifPresent(payment -> {
            if (payment.getStatus() != com.mymart.payment.entity.PaymentStatus.SUCCESS) {
                payment.setStatus(com.mymart.payment.entity.PaymentStatus.SUCCESS);
                payment.setSignatureVerified(true);
                paymentRepository.save(payment);
                markOrderPaid(payment.getOrderId(), payment.getMethod());
            }
        });
    }

    private void handleRefundUpdated(JsonNode root, RefundStatus status) {
        JsonNode entity = root.path("payload").path("refund").path("entity");
        String refundId = entity.path("id").asText(null);
        if (refundId == null) return;

        Optional<PaymentRefund> refundOpt = refundRepository.findByRazorpayRefundId(refundId);
        if (refundOpt.isEmpty()) {
            log.warn("Webhook: no refund record found for razorpay_refund_id {}", refundId);
            return;
        }
        PaymentRefund refund = refundOpt.get();
        refund.setRefundStatus(status);
        refundRepository.save(refund);

        Payment payment = paymentRepository.findById(refund.getPaymentId()).orElse(null);
        if (payment == null) return;

        if (status == RefundStatus.FAILED) {
            BigDecimal reversed = payment.getRefundAmount().subtract(refund.getRefundAmount());
            payment.setRefundAmount(reversed.max(BigDecimal.ZERO));
            if (payment.getRefundAmount().compareTo(BigDecimal.ZERO) == 0
                    && payment.getStatus() != com.mymart.payment.entity.PaymentStatus.SUCCESS) {
                payment.setStatus(com.mymart.payment.entity.PaymentStatus.SUCCESS);
            } else if (payment.getRefundAmount().compareTo(BigDecimal.ZERO) > 0) {
                payment.setStatus(com.mymart.payment.entity.PaymentStatus.PARTIALLY_REFUNDED);
            }
        } else {
            if (payment.getRefundAmount().compareTo(payment.getAmount()) >= 0) {
                payment.setStatus(com.mymart.payment.entity.PaymentStatus.REFUNDED);
                markOrderRefunded(payment.getOrderId());
            } else if (payment.getRefundAmount().compareTo(BigDecimal.ZERO) > 0) {
                payment.setStatus(com.mymart.payment.entity.PaymentStatus.PARTIALLY_REFUNDED);
            }
        }
        paymentRepository.save(payment);
        log.info("Webhook: refund {} status -> {}", refundId, status);
    }

    private String extractPaymentId(JsonNode root) {
        JsonNode id = root.path("payload").path("payment").path("entity").path("id");
        return id.isMissingNode() || id.isNull() ? null : id.asText();
    }

    private void markOrderPaid(Long orderId, String paymentMethod) {
        try {
            orderClient.markOrderPaid(orderId, paymentMethod != null
                    ? Map.of("paymentMethod", paymentMethod) : Map.of());
        } catch (Exception e) {
            log.error("Failed to mark order {} as paid via webhook: {}", orderId, e.getMessage());
        }
    }

    private void markOrderPaymentFailed(Long orderId, String reason) {
        try {
            orderClient.markOrderPaymentFailed(orderId,
                    reason != null ? Map.of("reason", reason) : Map.of());
        } catch (Exception e) {
            log.error("Failed to mark order {} payment failed via webhook: {}", orderId, e.getMessage());
        }
    }

    private void markOrderRefunded(Long orderId) {
        try {
            orderClient.markOrderRefunded(orderId);
        } catch (Exception e) {
            log.error("Failed to mark order {} as refunded via webhook: {}", orderId, e.getMessage());
        }
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }
}
