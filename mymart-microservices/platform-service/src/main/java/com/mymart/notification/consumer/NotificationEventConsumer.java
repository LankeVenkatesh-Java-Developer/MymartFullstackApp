package com.mymart.notification.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.notification.service.NotificationService;
import com.mymart.notification.service.ProcessedEventService;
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
    private final ProcessedEventService processedEventService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = NOTIFICATION_EVENTS_TOPIC, groupId = "notification-service",
            containerFactory = "kafkaListenerContainerFactory")
    public void handleNotificationEvent(String payload) throws Exception {
        // Exceptions propagate to the container's DefaultErrorHandler, which
        // retries and then publishes to the dead-letter topic. Do NOT swallow
        // them here or failed events would be silently dropped.
        JsonNode event = objectMapper.readTree(payload);
        String eventId = event.path("eventId").asText("");
        if (processedEventService.isProcessed(eventId)) {
            log.info("Skipping already-processed notification event {}", eventId);
            return;
        }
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
        processedEventService.markProcessed(NOTIFICATION_EVENTS_TOPIC, eventId);
        log.info("Created in-app notification for user {}: {}", userId, title);
    }
}
