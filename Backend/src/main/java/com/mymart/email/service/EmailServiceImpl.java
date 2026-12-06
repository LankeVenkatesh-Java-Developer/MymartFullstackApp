package com.mymart.email.service;

import com.mymart.email.config.MailConfig;
import com.mymart.email.config.SmtpConfig;
import com.mymart.email.template.EmailTemplateService;
import com.mymart.notification.entity.NotificationPreference;
import com.mymart.notification.repository.NotificationPreferenceRepository;
import com.mymart.order.entity.Order;
import com.mymart.order.entity.OrderItem;
import com.mymart.payment.entity.Payment;
import com.mymart.user.entity.Role;
import com.mymart.user.entity.User;
import com.mymart.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Email facade. All public methods are safe to call inside a transaction: email
 * data is extracted eagerly (entities may have lazy associations and
 * open-in-view is disabled) and the actual SMTP send is deferred until after
 * the transaction commits, then executed asynchronously.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final MailConfig mailConfig;
    private final EmailAsyncSender asyncSender;
    private final EmailTemplateService templates;
    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    @Override
    public boolean isEnabled() {
        return mailConfig.resolveEffectiveConfig().isEnabled();
    }

    @Override
    public void sendWelcomeEmail(User user) {
        UserEmailData data = UserEmailData.of(user);
        afterCommit(() -> asyncSender.sendWelcome(data));
    }

    @Override
    public void sendEmailVerification(User user, String token) {
        UserEmailData data = UserEmailData.of(user);
        afterCommit(() -> asyncSender.sendVerification(data, token));
    }

    @Override
    public void sendPasswordResetEmail(User user, String token) {
        UserEmailData data = UserEmailData.of(user);
        afterCommit(() -> asyncSender.sendPasswordReset(data, token));
    }

    @Override
    public void sendOrderConfirmation(Order order) {
        if (!wantsOrderEmails(order.getUser())) return;
        OrderEmailData data = OrderEmailData.of(order, templates);
        afterCommit(() -> asyncSender.sendOrderConfirmation(data));
    }

    @Override
    public void sendPaymentConfirmation(Order order, Payment payment) {
        if (!wantsOrderEmails(order.getUser())) return;
        OrderEmailData data = OrderEmailData.of(order, templates);
        PaymentEmailData pay = PaymentEmailData.of(payment, templates);
        afterCommit(() -> asyncSender.sendPaymentConfirmation(data, pay));
    }

    @Override
    public void sendPaymentFailed(Order order, String reason) {
        if (!wantsOrderEmails(order.getUser())) return;
        OrderEmailData data = OrderEmailData.of(order, templates);
        afterCommit(() -> asyncSender.sendPaymentFailed(data, reason));
    }

    @Override
    public void sendShippingNotification(Order order) {
        if (!wantsOrderEmails(order.getUser())) return;
        OrderEmailData data = OrderEmailData.of(order, templates);
        afterCommit(() -> asyncSender.sendShipping(data));
    }

    @Override
    public void sendDeliveryConfirmation(Order order) {
        if (!wantsOrderEmails(order.getUser())) return;
        OrderEmailData data = OrderEmailData.of(order, templates);
        afterCommit(() -> asyncSender.sendDelivery(data));
    }

    @Override
    public void sendOrderCancelled(Order order, String reason) {
        if (!wantsOrderEmails(order.getUser())) return;
        OrderEmailData data = OrderEmailData.of(order, templates);
        afterCommit(() -> asyncSender.sendOrderCancelled(data, reason));
    }

    @Override
    public void sendAdminNewOrderNotification(Order order) {
        OrderEmailData data = OrderEmailData.of(order, templates);
        List<AdminEmailData> admins = userRepository.findByRole(Role.ADMIN).stream()
                .map(AdminEmailData::of)
                .toList();
        if (admins.isEmpty()) return;
        afterCommit(() -> asyncSender.sendAdminNewOrder(admins, data));
    }

    @Override
    public void sendSimpleEmail(String to, String subject, String htmlBody) {
        if (!isEnabled() || to == null || to.isBlank()) return;
        afterCommit(() -> asyncSender.sendSimple(to, subject, htmlBody));
    }

    // ------------------------------------------------------------------

    private boolean wantsOrderEmails(User user) {
        if (user == null) return false;
        NotificationPreference prefs = preferenceRepository.findByUser_Id(user.getId()).orElse(null);
        if (prefs == null) return true;
        return prefs.isEmailEnabled() && prefs.isOrderUpdates();
    }

    private void afterCommit(Runnable task) {
        if (!isEnabled()) {
            log.debug("Email notifications disabled - skipping send");
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    // ------------------------------------------------------------------
    // Data carriers (extracted eagerly inside the transaction)
    // ------------------------------------------------------------------

    public record UserEmailData(Long id, String firstName, String email) {
        static UserEmailData of(User u) {
            return new UserEmailData(u.getId(), u.getFirstName(), u.getEmail());
        }
    }

    public record OrderEmailData(
            Long orderId,
            String orderNumber,
            String customerFirstName,
            String customerEmail,
            List<EmailTemplateService.OrderItemRow> items,
            Map<String, String> totals,
            String estimatedDelivery,
            String trackingNumber,
            String paymentMethod,
            String paymentStatus,
            String total,
            int itemCount) {

        static OrderEmailData of(Order o, EmailTemplateService templates) {
            NumberFormat inr = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            List<EmailTemplateService.OrderItemRow> rows = new ArrayList<>();
            int count = 0;
            if (o.getItems() != null) {
                for (OrderItem item : o.getItems()) {
                    rows.add(new EmailTemplateService.OrderItemRow(
                            item.getProductName(),
                            item.getQuantity(),
                            inr.format(item.getTotal())));
                    count += item.getQuantity();
                }
            }
            Map<String, String> totals = new LinkedHashMap<>();
            totals.put("Subtotal", inr.format(o.getSubtotal()));
            if (o.getDiscount() != null && o.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
                totals.put("Discount", "-" + inr.format(o.getDiscount()));
            }
            totals.put("Shipping", o.getShipping() != null && o.getShipping().compareTo(BigDecimal.ZERO) == 0
                    ? "FREE" : inr.format(o.getShipping()));
            totals.put("Tax (GST)", inr.format(o.getTax()));
            totals.put("Total", inr.format(o.getTotal()));

            return new OrderEmailData(
                    o.getId(),
                    o.getOrderNumber(),
                    o.getUser() != null ? o.getUser().getFirstName() : "Customer",
                    o.getUser() != null ? o.getUser().getEmail() : null,
                    rows,
                    totals,
                    o.getEstimatedDelivery() != null ? o.getEstimatedDelivery().toString() : "TBD",
                    o.getTrackingNumber(),
                    o.getPaymentMethod(),
                    o.getPaymentStatus() != null ? o.getPaymentStatus().name() : null,
                    inr.format(o.getTotal()),
                    count);
        }
    }

    public record PaymentEmailData(String paymentNumber, String amount, String method) {
        static PaymentEmailData of(Payment p, EmailTemplateService templates) {
            NumberFormat inr = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            return new PaymentEmailData(
                    p.getPaymentNumber(),
                    inr.format(p.getAmount()),
                    p.getMethod() != null ? p.getMethod().replace('_', ' ') : "Online");
        }
    }

    public record AdminEmailData(Long id, String firstName, String email) {
        static AdminEmailData of(User u) {
            return new AdminEmailData(u.getId(), u.getFirstName(), u.getEmail());
        }
    }
}
