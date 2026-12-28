package com.mymart.order.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes payment-events published by payment-service and applies order
 * payment-status transitions. Replaces the previous synchronous Feign
 * callbacks from payment-service to order-service.
 *
 * The underlying {@link OrderService#markOrderPaid},
 * {@link OrderService#markOrderPaymentFailed} and
 * {@link OrderService#markOrderRefunded} methods are idempotent, so Kafka
 * redeliveries are safe.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    public static final String PAYMENT_EVENTS_TOPIC = "payment-events";

    private final OrderService orderService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = PAYMENT_EVENTS_TOPIC, groupId = "order-service",
            containerFactory = "kafkaListenerContainerFactory")
    public void handlePaymentEvent(String payload) throws Exception {
        // Exceptions propagate to the container's DefaultErrorHandler, which
        // retries and then publishes to the dead-letter topic.
        JsonNode event = objectMapper.readTree(payload);
        String eventType = event.path("eventType").asText("");
        Long orderId = event.hasNonNull("orderId") ? event.get("orderId").asLong() : null;
        if (orderId == null) {
            log.warn("Payment event missing orderId: {}", payload);
            return;
        }
        String orderNumber = event.path("orderNumber").asText(null);

        switch (eventType) {
            case "ORDER_PAID" -> {
                String paymentMethod = event.path("paymentMethod").asText(null);
                orderService.markOrderPaid(orderId, paymentMethod);
                log.info("Order {} marked paid via payment event", orderNumber);
            }
            case "ORDER_PAYMENT_FAILED" -> {
                String reason = event.path("reason").asText(null);
                orderService.markOrderPaymentFailed(orderId, reason);
                log.info("Order {} payment marked failed via payment event", orderNumber);
            }
            case "ORDER_REFUNDED" -> {
                orderService.markOrderRefunded(orderId);
                log.info("Order {} marked refunded via payment event", orderNumber);
            }
            default -> log.info("Ignoring payment event type: {}", eventType);
        }
    }
}
