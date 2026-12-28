package com.mymart.order.event;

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
 * Publishes order-domain events via the transactional outbox.
 * notification-service consumes these to send emails and in-app notifications
 * (replaces the monolith's synchronous EmailService / NotificationService calls).
 *
 * <p>Events are written to {@code outbox_events} in the SAME transaction as the
 * business change; {@code OutboxRelay} publishes them to Kafka asynchronously.
 * This guarantees no event is lost between commit and publish.</p>
 *
 * Topics:
 *   email-events        - order confirmation, shipping, delivery, cancellation
 *   notification-events - in-app notification records
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    public static final String EMAIL_EVENTS_TOPIC = "email-events";
    public static final String NOTIFICATION_EVENTS_TOPIC = "notification-events";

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
     * @param emailType one of: ORDER_CONFIRMATION, ORDER_CANCELLED, SHIPPING, DELIVERY
     */
    public void publishOrderEmail(String emailType, Long userId, String email,
                                  String orderNumber, String customerName,
                                  java.math.BigDecimal total) {
        Map<String, Object> event = newEvent();
        event.put("eventType", emailType);
        event.put("userId", userId);
        event.put("email", email);
        event.put("orderNumber", orderNumber);
        event.put("customerName", customerName);
        event.put("total", total);
        event.put("timestamp", java.time.LocalDateTime.now().toString());
        enqueue(EMAIL_EVENTS_TOPIC, String.valueOf(userId), event);
        log.info("Enqueued order email event {} for order {}", emailType, orderNumber);
    }

    /**
     * Publishes an ADMIN_NEW_ORDER email event - notification-service fans out
     * to all admin users (replaces monolith's sendAdminNewOrderNotification).
     */
    public void publishAdminNewOrderEmail(Long userId, String customerEmail,
                                          String orderNumber, String customerName,
                                          java.math.BigDecimal total, int itemCount) {
        Map<String, Object> event = newEvent();
        event.put("eventType", "ADMIN_NEW_ORDER");
        event.put("userId", userId);
        event.put("email", customerEmail);
        event.put("orderNumber", orderNumber);
        event.put("customerName", customerName);
        event.put("customerEmail", customerEmail);
        event.put("total", total);
        event.put("itemCount", itemCount);
        event.put("timestamp", java.time.LocalDateTime.now().toString());
        enqueue(EMAIL_EVENTS_TOPIC, String.valueOf(userId), event);
        log.info("Enqueued admin new-order email event for order {}", orderNumber);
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
