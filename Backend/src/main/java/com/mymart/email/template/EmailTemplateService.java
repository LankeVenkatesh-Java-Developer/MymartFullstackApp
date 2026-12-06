package com.mymart.email.template;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Builds responsive, branded HTML email bodies for all MyMart notifications.
 * All dynamic values are HTML-escaped before interpolation.
 */
@Service
public class EmailTemplateService {

    private static final String PRIMARY = "#2563EB";
    private static final String PRIMARY_DARK = "#1D4ED8";
    private static final String TEXT = "#1E293B";
    private static final String MUTED = "#64748B";
    private static final String BORDER = "#E2E8F0";
    private static final String BG = "#F1F5F9";
    private static final String SUCCESS = "#059669";
    private static final String WARNING = "#D97706";
    private static final String ERROR = "#DC2626";

    @Value("${app.email.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    // ------------------------------------------------------------------
    // Public template methods
    // ------------------------------------------------------------------

    public String welcomeEmail(String firstName, String loginUrl) {
        String content = """
                <h2 style="margin:0 0 12px;color:%s;">Welcome to MyMart, %s!</h2>
                <p style="margin:0 0 16px;">Your account has been created successfully. You can now start shopping for the best products at unbeatable prices.</p>
                <table role="presentation" cellpadding="0" cellspacing="0" style="margin:24px 0;">
                  <tr><td style="border-radius:8px;background:%s;">
                    <a href="%s" style="display:inline-block;padding:12px 28px;color:#ffffff;text-decoration:none;font-weight:600;">Start Shopping</a>
                  </td></tr>
                </table>
                <p style="margin:0;color:%s;font-size:13px;">If you did not create this account, please ignore this email.</p>
                """.formatted(TEXT, esc(firstName), PRIMARY, esc(loginUrl), MUTED);
        return layout("Welcome to MyMart", content);
    }

    public String emailVerificationEmail(String firstName, String verifyUrl) {
        String content = """
                <h2 style="margin:0 0 12px;color:%s;">Verify your email address</h2>
                <p style="margin:0 0 16px;">Hi %s, please verify your email address to secure your MyMart account.</p>
                <table role="presentation" cellpadding="0" cellspacing="0" style="margin:24px 0;">
                  <tr><td style="border-radius:8px;background:%s;">
                    <a href="%s" style="display:inline-block;padding:12px 28px;color:#ffffff;text-decoration:none;font-weight:600;">Verify Email</a>
                  </td></tr>
                </table>
                <p style="margin:0 0 8px;color:%s;font-size:13px;">This link expires in 24 hours. If the button doesn't work, copy and paste this URL into your browser:</p>
                <p style="margin:0 0 16px;word-break:break-all;"><a href="%s" style="color:%s;">%s</a></p>
                <p style="margin:0;color:%s;font-size:13px;">If you did not request this, you can safely ignore this email.</p>
                """.formatted(TEXT, esc(firstName), PRIMARY, esc(verifyUrl), MUTED, esc(verifyUrl), PRIMARY, esc(verifyUrl), MUTED);
        return layout("Verify your MyMart email", content);
    }

    public String passwordResetEmail(String firstName, String resetUrl) {
        String content = """
                <h2 style="margin:0 0 12px;color:%s;">Reset your password</h2>
                <p style="margin:0 0 16px;">Hi %s, we received a request to reset your MyMart password. Click the button below to choose a new password.</p>
                <table role="presentation" cellpadding="0" cellspacing="0" style="margin:24px 0;">
                  <tr><td style="border-radius:8px;background:%s;">
                    <a href="%s" style="display:inline-block;padding:12px 28px;color:#ffffff;text-decoration:none;font-weight:600;">Reset Password</a>
                  </td></tr>
                </table>
                <p style="margin:0 0 8px;color:%s;font-size:13px;">This link expires in 1 hour. If you did not request a password reset, please ignore this email - your password will remain unchanged.</p>
                <p style="margin:0;word-break:break-all;"><a href="%s" style="color:%s;">%s</a></p>
                """.formatted(TEXT, esc(firstName), PRIMARY, esc(resetUrl), MUTED, esc(resetUrl), PRIMARY, esc(resetUrl));
        return layout("MyMart - Password Reset", content);
    }

    public String orderConfirmationEmail(String firstName, String orderNumber, List<OrderItemRow> items,
                                         Map<String, String> totals, String estimatedDelivery, String viewUrl) {
        StringBuilder rows = new StringBuilder();
        for (OrderItemRow item : items) {
            rows.append("<tr>")
                .append("<td style=\"padding:10px 0;border-bottom:1px solid ").append(BORDER)
                .append(";color:").append(TEXT).append(";\">").append(esc(item.name())).append("</td>")
                .append("<td style=\"padding:10px 0;border-bottom:1px solid ").append(BORDER)
                .append(";color:").append(MUTED).append(";text-align:center;\">x").append(item.quantity()).append("</td>")
                .append("<td style=\"padding:10px 0;border-bottom:1px solid ").append(BORDER)
                .append(";color:").append(TEXT).append(";text-align:right;\">").append(esc(item.total())).append("</td>")
                .append("</tr>");
        }
        String totalsHtml = totalsHtml(totals);
        String content = """
                <h2 style="margin:0 0 12px;color:%s;">Order Confirmed</h2>
                <p style="margin:0 0 16px;">Hi %s, thank you for your order! Your order <b>%s</b> has been placed successfully.</p>
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="margin:16px 0;border:1px solid %s;border-radius:8px;">
                  <tr><td style="padding:12px 16px;">
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                      %s
                    </table>
                  </td></tr>
                </table>
                %s
                <p style="margin:16px 0 0;color:%s;font-size:13px;">Estimated delivery: <b>%s</b></p>
                <table role="presentation" cellpadding="0" cellspacing="0" style="margin:24px 0;">
                  <tr><td style="border-radius:8px;background:%s;">
                    <a href="%s" style="display:inline-block;padding:12px 28px;color:#ffffff;text-decoration:none;font-weight:600;">Track Order</a>
                  </td></tr>
                </table>
                """.formatted(TEXT, esc(firstName), esc(orderNumber), BORDER, rows.toString(), totalsHtml,
                MUTED, esc(estimatedDelivery), PRIMARY, esc(viewUrl));
        return layout("Order Confirmation - " + orderNumber, content);
    }

    public String paymentConfirmationEmail(String firstName, String orderNumber, String amount,
                                           String paymentMethod, String paymentId) {
        String content = """
                <div style="text-align:center;margin:0 0 20px;">
                  <div style="display:inline-block;width:56px;height:56px;border-radius:50%%;background:%s;text-align:center;line-height:56px;font-size:28px;color:#ffffff;">&#10003;</div>
                </div>
                <h2 style="margin:0 0 12px;color:%s;text-align:center;">Payment Successful</h2>
                <p style="margin:0 0 16px;text-align:center;">Hi %s, your payment for order <b>%s</b> has been received successfully.</p>
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="margin:16px 0;border:1px solid %s;border-radius:8px;">
                  <tr><td style="padding:14px 16px;">
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="font-size:14px;">
                      <tr><td style="padding:6px 0;color:%s;">Amount Paid</td><td style="padding:6px 0;color:%s;text-align:right;font-weight:600;">%s</td></tr>
                      <tr><td style="padding:6px 0;color:%s;">Payment Method</td><td style="padding:6px 0;color:%s;text-align:right;">%s</td></tr>
                      <tr><td style="padding:6px 0;color:%s;">Payment ID</td><td style="padding:6px 0;color:%s;text-align:right;font-family:monospace;font-size:12px;">%s</td></tr>
                      <tr><td style="padding:6px 0;color:%s;">Order Number</td><td style="padding:6px 0;color:%s;text-align:right;">%s</td></tr>
                    </table>
                  </td></tr>
                </table>
                <p style="margin:0;color:%s;font-size:13px;text-align:center;">A receipt has been generated for this transaction.</p>
                """.formatted(SUCCESS, TEXT, esc(firstName), esc(orderNumber), BORDER,
                MUTED, TEXT, esc(amount), MUTED, TEXT, esc(paymentMethod),
                MUTED, TEXT, esc(paymentId), MUTED, TEXT, esc(orderNumber), MUTED);
        return layout("Payment Confirmation - " + orderNumber, content);
    }

    public String paymentFailedEmail(String firstName, String orderNumber, String amount, String reason) {
        String content = """
                <div style="text-align:center;margin:0 0 20px;">
                  <div style="display:inline-block;width:56px;height:56px;border-radius:50%%;background:%s;text-align:center;line-height:56px;font-size:28px;color:#ffffff;">&#10007;</div>
                </div>
                <h2 style="margin:0 0 12px;color:%s;text-align:center;">Payment Failed</h2>
                <p style="margin:0 0 16px;text-align:center;">Hi %s, we were unable to process your payment of <b>%s</b> for order <b>%s</b>.</p>
                <p style="margin:0 0 16px;color:%s;font-size:14px;text-align:center;">Reason: %s</p>
                <p style="margin:0;color:%s;font-size:13px;text-align:center;">Don't worry - your order is still saved. You can retry the payment from your orders page.</p>
                """.formatted(ERROR, TEXT, esc(firstName), esc(amount), esc(orderNumber),
                MUTED, esc(reason != null ? reason : "Payment could not be completed"), MUTED);
        return layout("Payment Failed - " + orderNumber, content);
    }

    public String shippingEmail(String firstName, String orderNumber, String trackingNumber,
                                String carrier, String estimatedDelivery) {
        String trackingRow = (trackingNumber != null && !trackingNumber.isBlank())
                ? "<tr><td style=\"padding:6px 0;color:" + MUTED + ";\">Tracking Number</td>"
                + "<td style=\"padding:6px 0;color:" + TEXT + ";text-align:right;font-family:monospace;\">" + esc(trackingNumber) + "</td></tr>"
                : "";
        String carrierRow = (carrier != null && !carrier.isBlank())
                ? "<tr><td style=\"padding:6px 0;color:" + MUTED + ";\">Carrier</td>"
                + "<td style=\"padding:6px 0;color:" + TEXT + ";text-align:right;\">" + esc(carrier) + "</td></tr>"
                : "";
        String content = """
                <h2 style="margin:0 0 12px;color:%s;">Your order has shipped!</h2>
                <p style="margin:0 0 16px;">Hi %s, great news - your order <b>%s</b> is on its way.</p>
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="margin:16px 0;border:1px solid %s;border-radius:8px;">
                  <tr><td style="padding:14px 16px;">
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="font-size:14px;">
                      %s
                      %s
                      <tr><td style="padding:6px 0;color:%s;">Estimated Delivery</td><td style="padding:6px 0;color:%s;text-align:right;font-weight:600;">%s</td></tr>
                    </table>
                  </td></tr>
                </table>
                <p style="margin:0;color:%s;font-size:13px;">You can track your package anytime from your orders page.</p>
                """.formatted(TEXT, esc(firstName), esc(orderNumber), BORDER, trackingRow, carrierRow,
                MUTED, TEXT, esc(estimatedDelivery), MUTED);
        return layout("Order Shipped - " + orderNumber, content);
    }

    public String deliveryEmail(String firstName, String orderNumber) {
        String content = """
                <div style="text-align:center;margin:0 0 20px;">
                  <div style="display:inline-block;width:56px;height:56px;border-radius:50%%;background:%s;text-align:center;line-height:56px;font-size:28px;color:#ffffff;">&#128666;</div>
                </div>
                <h2 style="margin:0 0 12px;color:%s;text-align:center;">Order Delivered</h2>
                <p style="margin:0 0 16px;text-align:center;">Hi %s, your order <b>%s</b> has been delivered. We hope you love your purchase!</p>
                <p style="margin:0;color:%s;font-size:13px;text-align:center;">If you have any issues with your order, please contact our support team within 7 days.</p>
                """.formatted(SUCCESS, TEXT, esc(firstName), esc(orderNumber), MUTED);
        return layout("Order Delivered - " + orderNumber, content);
    }

    public String orderCancelledEmail(String firstName, String orderNumber, String reason) {
        String reasonHtml = (reason != null && !reason.isBlank())
                ? "<p style=\"margin:0 0 16px;color:" + MUTED + ";font-size:14px;\">Reason: " + esc(reason) + "</p>"
                : "";
        String content = """
                <h2 style="margin:0 0 12px;color:%s;">Order Cancelled</h2>
                <p style="margin:0 0 16px;">Hi %s, your order <b>%s</b> has been cancelled.</p>
                %s
                <p style="margin:0;color:%s;font-size:13px;">If you paid online, any refund will be processed to your original payment method within 5-7 business days.</p>
                """.formatted(TEXT, esc(firstName), esc(orderNumber), reasonHtml, MUTED);
        return layout("Order Cancelled - " + orderNumber, content);
    }

    public String adminNewOrderEmail(String adminName, String orderNumber, String customerName,
                                     String customerEmail, String total, int itemCount, String viewUrl) {
        String content = """
                <h2 style="margin:0 0 12px;color:%s;">New Order Received</h2>
                <p style="margin:0 0 16px;">Hi %s, a new order has been placed on MyMart.</p>
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="margin:16px 0;border:1px solid %s;border-radius:8px;">
                  <tr><td style="padding:14px 16px;">
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="font-size:14px;">
                      <tr><td style="padding:6px 0;color:%s;">Order Number</td><td style="padding:6px 0;color:%s;text-align:right;font-weight:600;">%s</td></tr>
                      <tr><td style="padding:6px 0;color:%s;">Customer</td><td style="padding:6px 0;color:%s;text-align:right;">%s (%s)</td></tr>
                      <tr><td style="padding:6px 0;color:%s;">Items</td><td style="padding:6px 0;color:%s;text-align:right;">%d</td></tr>
                      <tr><td style="padding:6px 0;color:%s;">Order Total</td><td style="padding:6px 0;color:%s;text-align:right;font-weight:600;">%s</td></tr>
                    </table>
                  </td></tr>
                </table>
                <table role="presentation" cellpadding="0" cellspacing="0" style="margin:8px 0 0;">
                  <tr><td style="border-radius:8px;background:%s;">
                    <a href="%s" style="display:inline-block;padding:12px 28px;color:#ffffff;text-decoration:none;font-weight:600;">View Order</a>
                  </td></tr>
                </table>
                """.formatted(TEXT, esc(adminName), BORDER,
                MUTED, TEXT, esc(orderNumber),
                MUTED, TEXT, esc(customerName), esc(customerEmail),
                MUTED, TEXT, itemCount,
                MUTED, TEXT, esc(total),
                PRIMARY, esc(viewUrl));
        return layout("New Order - " + orderNumber, content);
    }

    public String genericEmail(String title, String bodyHtml) {
        return layout(title, "<h2 style=\"margin:0 0 12px;color:" + TEXT + ";\">" + esc(title) + "</h2>" + bodyHtml);
    }

    // ------------------------------------------------------------------
    // Layout & helpers
    // ------------------------------------------------------------------

    private String layout(String title, String content) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0"><title>%s</title></head>
                <body style="margin:0;padding:0;background:%s;font-family:'Segoe UI',Arial,Helvetica,sans-serif;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:%s;padding:32px 16px;">
                    <tr><td align="center">
                      <table role="presentation" width="600" cellpadding="0" cellspacing="0" style="max-width:600px;width:100%%;">
                        <!-- Header -->
                        <tr><td style="background:%s;border-radius:12px 12px 0 0;padding:24px 32px;text-align:center;">
                          <span style="font-size:26px;font-weight:800;color:#ffffff;letter-spacing:-0.5px;">MyMart</span>
                        </td></tr>
                        <!-- Body -->
                        <tr><td style="background:#ffffff;padding:32px;border-left:1px solid %s;border-right:1px solid %s;">
                          %s
                        </td></tr>
                        <!-- Footer -->
                        <tr><td style="background:%s;border-radius:0 0 12px 12px;padding:20px 32px;text-align:center;border:1px solid %s;border-top:none;">
                          <p style="margin:0 0 6px;color:%s;font-size:12px;">This is an automated email from MyMart. Please do not reply.</p>
                          <p style="margin:0;color:%s;font-size:12px;">&copy; %d MyMart. All rights reserved.</p>
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """.formatted(esc(title), BG, BG, PRIMARY_DARK, BORDER, BORDER, content,
                BG, BORDER, MUTED, MUTED, LocalDateTime.now().getYear());
    }

    private String totalsHtml(Map<String, String> totals) {
        if (totals == null || totals.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"font-size:14px;\">");
        totals.forEach((label, value) -> {
            boolean isTotal = "Total".equalsIgnoreCase(label);
            sb.append("<tr>")
              .append("<td style=\"padding:6px 0;color:").append(isTotal ? TEXT : MUTED)
              .append(";").append(isTotal ? "font-weight:700;" : "").append("\">").append(esc(label)).append("</td>")
              .append("<td style=\"padding:6px 0;color:").append(isTotal ? PRIMARY : TEXT)
              .append(";text-align:right;").append(isTotal ? "font-weight:700;" : "").append("\">")
              .append(esc(value)).append("</td></tr>");
        });
        sb.append("</table>");
        return sb.toString();
    }

    private String esc(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public String orderUrl(Long orderId) {
        return frontendUrl + "/orders/" + orderId;
    }

    public String adminOrderUrl(Long orderId) {
        return frontendUrl + "/admin/orders";
    }

    public String shopUrl() {
        return frontendUrl + "/products";
    }

    public String verifyEmailUrl(String token) {
        return frontendUrl + "/auth/verify-email?token=" + token;
    }

    public String passwordResetUrl(String token) {
        return frontendUrl + "/auth/reset-password?token=" + token;
    }

    public record OrderItemRow(String name, int quantity, String total) {}
}
