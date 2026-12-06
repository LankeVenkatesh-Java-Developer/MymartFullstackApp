package com.mymart.email.service;

import com.mymart.order.entity.Order;
import com.mymart.payment.entity.Payment;
import com.mymart.user.entity.User;

/**
 * Facade for all outbound email. Implementations must guarantee that emails are
 * only dispatched after the surrounding business transaction commits.
 */
public interface EmailService {

    boolean isEnabled();

    void sendWelcomeEmail(User user);

    void sendEmailVerification(User user, String token);

    void sendPasswordResetEmail(User user, String token);

    void sendOrderConfirmation(Order order);

    void sendPaymentConfirmation(Order order, Payment payment);

    void sendPaymentFailed(Order order, String reason);

    void sendShippingNotification(Order order);

    void sendDeliveryConfirmation(Order order);

    void sendOrderCancelled(Order order, String reason);

    void sendAdminNewOrderNotification(Order order);

    void sendSimpleEmail(String to, String subject, String htmlBody);
}
