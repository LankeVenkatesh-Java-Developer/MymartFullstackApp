package com.mymart.user.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publishes user-domain events to Kafka.
 * notification-service consumes these topics to send emails and create
 * in-app notifications (replaces the monolith's synchronous
 * EmailService / NotificationService calls).
 *
 * Topics:
 *   email-events        - transactional emails (welcome, verification, password reset)
 *   notification-events - in-app notification records
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    public static final String EMAIL_EVENTS_TOPIC = "email-events";
    public static final String NOTIFICATION_EVENTS_TOPIC = "notification-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * @param emailType one of: WELCOME, EMAIL_VERIFICATION, PASSWORD_RESET
     */
    @Async("eventPublisherExecutor")
    public void publishEmailEvent(String emailType, Long userId, String email,
                                  String firstName, String lastName, String token) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("eventType", emailType);
            event.put("userId", userId);
            event.put("email", email);
            event.put("firstName", firstName);
            event.put("lastName", lastName);
            event.put("token", token);
            event.put("timestamp", java.time.LocalDateTime.now().toString());
            kafkaTemplate.send(EMAIL_EVENTS_TOPIC, String.valueOf(userId), objectMapper.writeValueAsString(event));
            log.info("Published email event {} for user {}", emailType, userId);
        } catch (Exception e) {
            log.error("Failed to publish email event {} for user {}: {}", emailType, userId, e.getMessage());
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
