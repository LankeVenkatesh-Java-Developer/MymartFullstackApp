package com.mymart.notification.service;

import com.mymart.notification.config.SmtpConfig;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Async worker that performs the actual SMTP send. All methods run on the
 * notification executor and must never throw - failures are logged only.
 * Never log message bodies, tokens, OTPs or credentials.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailSender {

    private final EmailSettingsService settingsService;

    @Async("notificationExecutor")
    public void send(String to, String subject, String htmlBody) {
        try {
            SmtpConfig config = settingsService.resolveEffectiveConfig();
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
