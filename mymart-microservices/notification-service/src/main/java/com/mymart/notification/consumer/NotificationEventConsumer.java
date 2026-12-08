package com.mymart.notification.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes notification-events published by user/order/payment services
 * and creates in-app notification records.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    public static final String NOTIFICATION_EVENTS_TOPIC = "notification-events";

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = NOTIFICATION_EVENTS_TOPIC, groupId = "notification-service",
            containerFactory = "kafkaListenerContainerFactory")
    public void handleNotificationEvent(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            if (!"CREATE_NOTIFICATION".equals(event.path("eventType").asText(""))) {
                log.info("Ignoring notification event type: {}", event.path("eventType").asText("unknown"));
                return;
            }
            Long userId = event.hasNonNull("userId") ? event.get("userId").asLong() : null;
            String type = event.path("type").asText("SYSTEM");
            String title = event.path("title").asText("Notification");
            String message = event.path("message").asText("");
            String referenceId = event.hasNonNull("referenceId") ? event.get("referenceId").asText() : null;

            notificationService.createNotification(userId, type, title, message, referenceId);
            log.info("Created in-app notification for user {}: {}", userId, title);
        } catch (Exception e) {
            log.error("Failed to process notification event: {}", e.getMessage(), e);
        }
    }
}
