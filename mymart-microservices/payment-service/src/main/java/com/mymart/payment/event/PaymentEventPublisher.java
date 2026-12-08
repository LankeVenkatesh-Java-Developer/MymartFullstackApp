package com.mymart.payment.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publishes payment-domain events to Kafka.
 * notification-service consumes these to send emails and in-app notifications
 * (replaces the monolith's synchronous EmailService / NotificationService calls).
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

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * @param emailType one of: PAYMENT_CONFIRMATION, PAYMENT_FAILED
     */
    @Async("eventPublisherExecutor")
    public void publishPaymentEmail(String emailType, Long userId, String email,
                                    String orderNumber, String customerName,
                                    java.math.BigDecimal amount) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("eventType", emailType);
            event.put("userId", userId);
            event.put("email", email);
            event.put("orderNumber", orderNumber);
            event.put("customerName", customerName);
            event.put("total", amount);
            event.put("timestamp", java.time.LocalDateTime.now().toString());
            kafkaTemplate.send(EMAIL_EVENTS_TOPIC, String.valueOf(userId), objectMapper.writeValueAsString(event));
            log.info("Published payment email event {} for order {}", emailType, orderNumber);
        } catch (Exception e) {
            log.error("Failed to publish payment email event {} for order {}: {}", emailType, orderNumber, e.getMessage());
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
