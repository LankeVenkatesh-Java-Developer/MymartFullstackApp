package com.mymart.email.service;

import com.mymart.email.config.MailConfig;
import com.mymart.email.config.SmtpConfig;
import com.mymart.email.service.EmailServiceImpl.AdminEmailData;
import com.mymart.email.service.EmailServiceImpl.OrderEmailData;
import com.mymart.email.service.EmailServiceImpl.PaymentEmailData;
import com.mymart.email.service.EmailServiceImpl.UserEmailData;
import com.mymart.email.template.EmailTemplateService;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Async worker that performs the actual SMTP send. All methods run on the
 * notification executor and must never throw - failures are logged only.
 * Never log message bodies, tokens, OTPs or credentials.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailAsyncSender {

    private final MailConfig mailConfig;
    private final EmailSettingsService settingsService;
    private final EmailTemplateService templates;

    @Async("notificationExecutor")
    public void sendWelcome(UserEmailData user) {
        String html = templates.welcomeEmail(user.firstName(), templates.shopUrl());
        send(user.email(), "Welcome to MyMart!", html);
    }

    @Async("notificationExecutor")
    public void sendVerification(UserEmailData user, String token) {
        String verifyUrl = templates.verifyEmailUrl(token);
        String html = templates.emailVerificationEmail(user.firstName(), verifyUrl);
        send(user.email(), "Verify your MyMart email", html);
    }

    @Async("notificationExecutor")
    public void sendPasswordReset(UserEmailData user, String token) {
        String resetUrl = templates.passwordResetUrl(token);
        String html = templates.passwordResetEmail(user.firstName(), resetUrl);
        send(user.email(), "MyMart - Password Reset", html);
    }

    @Async("notificationExecutor")
    public void sendOrderConfirmation(OrderEmailData order) {
        String html = templates.orderConfirmationEmail(
                order.customerFirstName(), order.orderNumber(), order.items(), order.totals(),
                order.estimatedDelivery(), templates.orderUrl(order.orderId()));
        send(order.customerEmail(), "Order Confirmation - " + order.orderNumber(), html);
    }

    @Async("notificationExecutor")
    public void sendPaymentConfirmation(OrderEmailData order, PaymentEmailData payment) {
        String html = templates.paymentConfirmationEmail(
                order.customerFirstName(), order.orderNumber(), payment.amount(),
                payment.method(), payment.paymentNumber());
        send(order.customerEmail(), "Payment Confirmation - " + order.orderNumber(), html);
    }

    @Async("notificationExecutor")
    public void sendPaymentFailed(OrderEmailData order, String reason) {
        String html = templates.paymentFailedEmail(
                order.customerFirstName(), order.orderNumber(), order.total(), reason);
        send(order.customerEmail(), "Payment Failed - " + order.orderNumber(), html);
    }

    @Async("notificationExecutor")
    public void sendShipping(OrderEmailData order) {
        String html = templates.shippingEmail(
                order.customerFirstName(), order.orderNumber(), order.trackingNumber(),
                null, order.estimatedDelivery());
        send(order.customerEmail(), "Order Shipped - " + order.orderNumber(), html);
    }

    @Async("notificationExecutor")
    public void sendDelivery(OrderEmailData order) {
        String html = templates.deliveryEmail(order.customerFirstName(), order.orderNumber());
        send(order.customerEmail(), "Order Delivered - " + order.orderNumber(), html);
    }

    @Async("notificationExecutor")
    public void sendOrderCancelled(OrderEmailData order, String reason) {
        String html = templates.orderCancelledEmail(order.customerFirstName(), order.orderNumber(), reason);
        send(order.customerEmail(), "Order Cancelled - " + order.orderNumber(), html);
    }

    @Async("notificationExecutor")
    public void sendAdminNewOrder(List<AdminEmailData> admins, OrderEmailData order) {
        String viewUrl = templates.adminOrderUrl(order.orderId());
        for (AdminEmailData admin : admins) {
            String html = templates.adminNewOrderEmail(
                    admin.firstName(), order.orderNumber(), order.customerFirstName(),
                    order.customerEmail(), order.total(), order.itemCount(), viewUrl);
            send(admin.email(), "New Order - " + order.orderNumber(), html);
        }
    }

    @Async("notificationExecutor")
    public void sendSimple(String to, String subject, String htmlBody) {
        send(to, subject, htmlBody);
    }

    // ------------------------------------------------------------------

    private void send(String to, String subject, String htmlBody) {
        try {
            SmtpConfig config = mailConfig.resolveEffectiveConfig();
            if (!config.isEnabled()) {
                log.debug("Email notifications disabled - skipping email to {}", maskEmail(to));
                return;
            }
            JavaMailSenderImpl sender = settingsService.buildSender(config);
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(config.getFromName() + " <" + config.getFromEmail() + ">");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            sender.send(message);
            log.info("Email sent to {}: {}", maskEmail(to), subject);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", maskEmail(to), e.getMessage());
        }
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int at = email.indexOf('@');
        return email.charAt(0) + "***" + email.substring(at);
    }
}
