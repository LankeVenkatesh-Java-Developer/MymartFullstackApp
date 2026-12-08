package com.mymart.order.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publishes order-domain events to Kafka.
 * notification-service consumes these to send emails and in-app notifications
 * (replaces the monolith's synchronous EmailService / NotificationService calls).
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

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * @param emailType one of: ORDER_CONFIRMATION, ORDER_CANCELLED, SHIPPING, DELIVERY
     */
    @Async("eventPublisherExecutor")
    public void publishOrderEmail(String emailType, Long userId, String email,
                                  String orderNumber, String customerName,
                                  java.math.BigDecimal total) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("eventType", emailType);
            event.put("userId", userId);
            event.put("email", email);
            event.put("orderNumber", orderNumber);
            event.put("customerName", customerName);
            event.put("total", total);
            event.put("timestamp", java.time.LocalDateTime.now().toString());
            kafkaTemplate.send(EMAIL_EVENTS_TOPIC, String.valueOf(userId), objectMapper.writeValueAsString(event));
            log.info("Published order email event {} for order {}", emailType, orderNumber);
        } catch (Exception e) {
            log.error("Failed to publish order email event {} for order {}: {}", emailType, orderNumber, e.getMessage());
        }
    }

    /**
     * Publishes an ADMIN_NEW_ORDER email event - notification-service fans out
     * to all admin users (replaces monolith's sendAdminNewOrderNotification).
     */
    @Async("eventPublisherExecutor")
    public void publishAdminNewOrderEmail(Long userId, String customerEmail,
                                          String orderNumber, String customerName,
                                          java.math.BigDecimal total, int itemCount) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("eventType", "ADMIN_NEW_ORDER");
            event.put("userId", userId);
            event.put("email", customerEmail);
            event.put("orderNumber", orderNumber);
            event.put("customerName", customerName);
            event.put("customerEmail", customerEmail);
            event.put("total", total);
            event.put("itemCount", itemCount);
            event.put("timestamp", java.time.LocalDateTime.now().toString());
            kafkaTemplate.send(EMAIL_EVENTS_TOPIC, String.valueOf(userId), objectMapper.writeValueAsString(event));
            log.info("Published admin new-order email event for order {}", orderNumber);
        } catch (Exception e) {
            log.error("Failed to publish admin new-order email event for order {}: {}", orderNumber, e.getMessage());
        }
    }

    @Async("eventPublisherExecutor")
    public void publishNotification(Long userId, String type, String title,
                                    String message, String referenceId) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("eventType", "CREATE_NOTIFICATION");
            event.put("userId", userId);
            event.put("type", type);
            event.put("title", title);
            event.put("message", message);
            event.put("referenceId", referenceId);
            event.put("timestamp", java.time.LocalDateTime.now().toString());
            kafkaTemplate.send(NOTIFICATION_EVENTS_TOPIC, String.valueOf(userId), objectMapper.writeValueAsString(event));
            log.info("Published notification event for user {}", userId);
        } catch (Exception e) {
            log.error("Failed to publish notification event for user {}: {}", userId, e.getMessage());
        }
    }
}
