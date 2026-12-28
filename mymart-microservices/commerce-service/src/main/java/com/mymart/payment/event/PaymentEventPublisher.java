package com.mymart.payment.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.common.outbox.OutboxEvent;
import com.mymart.common.outbox.OutboxEventRepository;
import com.mymart.common.tracing.CorrelationIdFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Publishes payment-domain events via the transactional outbox.
 * notification-service consumes these to send emails and in-app notifications
 * (replaces the monolith's synchronous EmailService / NotificationService calls).
 *
 * <p>Events are written to {@code outbox_events} in the SAME transaction as the
 * business change; {@code OutboxRelay} publishes them to Kafka asynchronously.
 * This guarantees no event is lost between commit and publish.</p>
 *
 * Topics:
 *   email-events        - payment confirmation, payment failed
 *   notification-events - in-app notification records
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {

    public static final String EMAIL_EVENTS_TOPIC = "email-events";
    public static final String NOTIFICATION_EVENTS_TOPIC = "notification-events";
    public static final String PAYMENT_EVENTS_TOPIC = "payment-events";

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Event envelope: every event carries a unique eventId (for consumer-side
     * idempotency), an eventVersion (for schema evolution) and the originating
     * request's correlationId (for distributed tracing).
     */
    private Map<String, Object> newEvent() {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventId", UUID.randomUUID().toString());
        event.put("eventVersion", 1);
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (correlationId != null) {
            event.put("correlationId", correlationId);
        }
        return event;
    }

    private void enqueue(String topic, String eventKey, Map<String, Object> event) {
        outboxRepository.save(OutboxEvent.builder()
                .topic(topic)
                .eventKey(eventKey)
                .payload(toJson(event))
                .createdAt(LocalDateTime.now())
                .attempts(0)
                .build());
    }

    private String toJson(Map<String, Object> event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize event payload", e);
        }
    }

    /**
     * @param emailType one of: PAYMENT_CONFIRMATION, PAYMENT_FAILED
     */
    public void publishPaymentEmail(String emailType, Long userId, String email,
                                    String orderNumber, String customerName,
                                    java.math.BigDecimal amount) {
        Map<String, Object> event = newEvent();
        event.put("eventType", emailType);
        event.put("userId", userId);
        event.put("email", email);
        event.put("orderNumber", orderNumber);
        event.put("customerName", customerName);
        event.put("total", amount);
        event.put("timestamp", java.time.LocalDateTime.now().toString());
        enqueue(EMAIL_EVENTS_TOPIC, String.valueOf(userId), event);
        log.info("Enqueued payment email event {} for order {}", emailType, orderNumber);
    }

    /**
     * Order lifecycle events consumed by order-service (replaces the previous
     * synchronous Feign callbacks). eventType is one of:
     * ORDER_PAID, ORDER_PAYMENT_FAILED, ORDER_REFUNDED.
     */
    public void publishOrderPaid(Long orderId, String orderNumber, String paymentMethod) {
        Map<String, Object> event = newEvent();
        event.put("eventType", "ORDER_PAID");
        event.put("orderId", orderId);
        event.put("orderNumber", orderNumber);
        event.put("paymentMethod", paymentMethod);
        event.put("timestamp", java.time.LocalDateTime.now().toString());
        enqueue(PAYMENT_EVENTS_TOPIC, String.valueOf(orderId), event);
        log.info("Enqueued ORDER_PAID event for order {}", orderNumber);
    }

    public void publishOrderPaymentFailed(Long orderId, String orderNumber, String reason) {
        Map<String, Object> event = newEvent();
        event.put("eventType", "ORDER_PAYMENT_FAILED");
        event.put("orderId", orderId);
        event.put("orderNumber", orderNumber);
        event.put("reason", reason);
        event.put("timestamp", java.time.LocalDateTime.now().toString());
        enqueue(PAYMENT_EVENTS_TOPIC, String.valueOf(orderId), event);
        log.info("Enqueued ORDER_PAYMENT_FAILED event for order {}", orderNumber);
    }

    public void publishOrderRefunded(Long orderId, String orderNumber) {
        Map<String, Object> event = newEvent();
        event.put("eventType", "ORDER_REFUNDED");
        event.put("orderId", orderId);
        event.put("orderNumber", orderNumber);
        event.put("timestamp", java.time.LocalDateTime.now().toString());
        enqueue(PAYMENT_EVENTS_TOPIC, String.valueOf(orderId), event);
        log.info("Enqueued ORDER_REFUNDED event for order {}", orderNumber);
    }

    public void publishNotification(Long userId, String type, String title,
                                    String message, String referenceId) {
        Map<String, Object> event = newEvent();
        event.put("eventType", "CREATE_NOTIFICATION");
        event.put("userId", userId);
        event.put("type", type);
        event.put("title", title);
        event.put("message", message);
        event.put("referenceId", referenceId);
        event.put("timestamp", java.time.LocalDateTime.now().toString());
        enqueue(NOTIFICATION_EVENTS_TOPIC, String.valueOf(userId), event);
        log.info("Enqueued notification event for user {}", userId);
    }
}
