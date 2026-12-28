package com.mymart.notification.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.notification.client.UserClient;
import com.mymart.notification.service.EmailSender;
import com.mymart.notification.service.EmailSettingsService;
import com.mymart.notification.service.NotificationService;
import com.mymart.notification.service.ProcessedEventService;
import com.mymart.notification.template.EmailTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Consumes email-events published by user-service, order-service and
 * payment-service. Event payloads are flat JSON maps with an "eventType" field.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailEventConsumer {

    public static final String EMAIL_EVENTS_TOPIC = "email-events";

    private final EmailSender emailSender;
    private final EmailSettingsService emailSettingsService;
    private final NotificationService notificationService;
    private final EmailTemplateService templates;
    private final UserClient userClient;
    private final ProcessedEventService processedEventService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = EMAIL_EVENTS_TOPIC, groupId = "notification-service",
            containerFactory = "kafkaListenerContainerFactory")
    public void handleEmailEvent(String payload) throws Exception {
        // Exceptions propagate to the container's DefaultErrorHandler, which
        // retries and then publishes to the dead-letter topic. Do NOT swallow
        // them here or failed events would be silently dropped.
        JsonNode event = objectMapper.readTree(payload);
        String eventId = event.path("eventId").asText("");
        if (processedEventService.isProcessed(eventId)) {
            log.info("Skipping already-processed email event {}", eventId);
            return;
        }
        String eventType = event.path("eventType").asText("");
        if (eventType.isBlank()) {
            log.warn("Email event missing eventType: {}", payload);
            return;
        }
        dispatch(eventType, event);
        processedEventService.markProcessed(EMAIL_EVENTS_TOPIC, eventId);
    }

    private void dispatch(String eventType, JsonNode event) {
        if (!emailSettingsService.isEmailEnabled()) {
            log.debug("Email disabled - skipping event {}", eventType);
            return;
        }
        String email = text(event, "email");
        Long userId = event.hasNonNull("userId") ? event.get("userId").asLong() : null;
        String firstName = firstName(event);

        switch (eventType) {
            case "WELCOME" -> {
                if (email != null) {
                    emailSender.send(email, "Welcome to MyMart!",
                            templates.welcomeEmail(firstName, templates.shopUrl()));
                }
            }
            case "EMAIL_VERIFICATION" -> {
                String token = text(event, "token");
                if (email != null && token != null) {
                    emailSender.send(email, "Verify your MyMart email",
                            templates.emailVerificationEmail(firstName, templates.verifyEmailUrl(token)));
                }
            }
            case "PASSWORD_RESET" -> {
                String token = text(event, "token");
                if (email != null && token != null) {
                    emailSender.send(email, "MyMart - Password Reset",
                            templates.passwordResetEmail(firstName, templates.passwordResetUrl(token)));
                }
            }
            case "ORDER_CONFIRMATION" -> {
                if (email == null || !wantsOrderEmails(userId)) return;
                String orderNumber = text(event, "orderNumber");
                emailSender.send(email, "Order Confirmation - " + orderNumber,
                        templates.orderConfirmationEmail(firstName, orderNumber,
                                templates.formatInr(event.get("total")), templates.orderUrl(orderNumber)));
            }
            case "ORDER_CANCELLED" -> {
                if (email == null || !wantsOrderEmails(userId)) return;
                String orderNumber = text(event, "orderNumber");
                emailSender.send(email, "Order Cancelled - " + orderNumber,
                        templates.orderCancelledEmail(firstName, orderNumber, text(event, "reason")));
            }
            case "SHIPPING" -> {
                if (email == null || !wantsOrderEmails(userId)) return;
                String orderNumber = text(event, "orderNumber");
                emailSender.send(email, "Order Shipped - " + orderNumber,
                        templates.shippingEmail(firstName, orderNumber, "5-7 business days"));
            }
            case "DELIVERY" -> {
                if (email == null || !wantsOrderEmails(userId)) return;
                String orderNumber = text(event, "orderNumber");
                emailSender.send(email, "Order Delivered - " + orderNumber,
                        templates.deliveryEmail(firstName, orderNumber));
            }
            case "PAYMENT_CONFIRMATION" -> {
                if (email == null || !wantsOrderEmails(userId)) return;
                String orderNumber = text(event, "orderNumber");
                emailSender.send(email, "Payment Confirmation - " + orderNumber,
                        templates.paymentConfirmationEmail(firstName, orderNumber,
                                templates.formatInr(event.get("total")), "Online Payment"));
            }
            case "PAYMENT_FAILED" -> {
                if (email == null || !wantsOrderEmails(userId)) return;
                String orderNumber = text(event, "orderNumber");
                emailSender.send(email, "Payment Failed - " + orderNumber,
                        templates.paymentFailedEmail(firstName, orderNumber,
                                templates.formatInr(event.get("total")), text(event, "reason")));
            }
            case "ADMIN_NEW_ORDER" -> handleAdminNewOrder(event);
            default -> log.info("Ignoring unknown email event type: {}", eventType);
        }
    }

    private void handleAdminNewOrder(JsonNode event) {
        var response = userClient.getAdmins();
        if (response == null || !response.isSuccess() || response.getData() == null) {
            log.warn("Cannot send admin new-order email: admin lookup failed");
            return;
        }
        String orderNumber = text(event, "orderNumber");
        String customerName = text(event, "customerName");
        String customerEmail = text(event, "customerEmail");
        String total = templates.formatInr(event.get("total"));
        int itemCount = event.hasNonNull("itemCount") ? event.get("itemCount").asInt() : 0;
        String viewUrl = templates.adminOrderUrl();

        for (Map<String, Object> admin : response.getData()) {
            String adminEmail = (String) admin.get("email");
            String adminName = (String) admin.get("firstName");
            if (adminEmail == null) continue;
            emailSender.send(adminEmail, "New Order - " + orderNumber,
                    templates.adminNewOrderEmail(adminName != null ? adminName : "Admin",
                            orderNumber, customerName, customerEmail, total, itemCount, viewUrl));
        }
    }

    private boolean wantsOrderEmails(Long userId) {
        return notificationService.wantsOrderEmails(userId);
    }

    private String firstName(JsonNode event) {
        String firstName = text(event, "firstName");
        if (firstName != null && !firstName.isBlank()) return firstName;
        String customerName = text(event, "customerName");
        if (customerName != null && !customerName.isBlank()) {
            return customerName.split(" ")[0];
        }
        return "Customer";
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : null;
    }
}
