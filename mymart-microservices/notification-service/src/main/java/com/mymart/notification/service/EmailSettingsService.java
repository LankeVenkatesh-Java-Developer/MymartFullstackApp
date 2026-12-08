package com.mymart.notification.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.notification.config.SmtpConfig;
import com.mymart.notification.dto.EmailSettingsRequest;
import com.mymart.notification.dto.EmailSettingsResponse;
import com.mymart.notification.dto.EmailTestResult;
import com.mymart.notification.entity.EmailSettings;
import com.mymart.notification.repository.EmailSettingsRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Properties;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailSettingsService {

    private static final String MASKED_PASSWORD = "••••••••••••";

    private final EmailSettingsRepository repository;
    private final EmailCryptoService cryptoService;

    @Value("${spring.mail.host:localhost}")
    private String envHost;

    @Value("${spring.mail.port:587}")
    private int envPort;

    @Value("${spring.mail.username:}")
    private String envUsername;

    @Value("${spring.mail.password:}")
    private String envPassword;

    @Value("${app.email.from:noreply@mymart.com}")
    private String envFromEmail;

    @Value("${app.email.from-name:MyMart}")
    private String envFromName;

    @Value("${spring.mail.properties.mail.smtp.auth:false}")
    private boolean envAuth;

    @Value("${spring.mail.properties.mail.smtp.starttls.enable:false}")
    private boolean envStarttls;

    @Value("${spring.mail.properties.mail.smtp.ssl.enable:false}")
    private boolean envSsl;

    @Transactional(readOnly = true)
    public EmailSettingsResponse getSettings() {
        return repository.findFirstByOrderByIdAsc()
                .map(this::toResponse)
                .orElseGet(this::envFallbackResponse);
    }

    @Transactional
    public EmailSettingsResponse saveSettings(EmailSettingsRequest request) {
        EmailSettings settings = repository.findFirstByOrderByIdAsc()
                .orElseGet(() -> EmailSettings.builder().build());

        settings.setSmtpHost(request.getSmtpHost().trim());
        settings.setSmtpPort(request.getSmtpPort());
        settings.setSmtpUsername(request.getSmtpUsername().trim());
        settings.setSenderEmail(request.getSenderEmail().trim());
        settings.setSenderName(request.getSenderName().trim());
        settings.setAuthEnabled(request.getAuthEnabled());
        settings.setStarttlsEnabled(request.getStarttlsEnabled());
        settings.setSslEnabled(request.getSslEnabled());
        settings.setEnabled(request.getEnabled());

        // Password is write-only: blank keeps the existing stored password
        if (request.getSmtpPassword() != null && !request.getSmtpPassword().isBlank()) {
            settings.setSmtpPasswordEncrypted(cryptoService.encrypt(request.getSmtpPassword()));
        } else if (settings.getSmtpPasswordEncrypted() == null) {
            throw new BadRequestException("SMTP password is required for initial configuration");
        }

        try {
            settings.setUpdatedBy(SecurityUtils.getCurrentUserEmail());
        } catch (Exception ignored) {
            settings.setUpdatedBy("system");
        }

        return toResponse(repository.save(settings));
    }

    /**
     * Tests the effective SMTP configuration by sending a real test email.
     */
    public EmailTestResult sendTestEmail(String to) {
        SmtpConfig config = resolveEffectiveConfig();
        if (!config.isEnabled()) {
            return EmailTestResult.builder()
                    .success(false)
                    .message("Email notifications are disabled in settings")
                    .durationMs(0)
                    .build();
        }
        if (config.getHost() == null || config.getHost().isBlank()) {
            return EmailTestResult.builder()
                    .success(false)
                    .message("SMTP host is not configured")
                    .durationMs(0)
                    .build();
        }

        long start = System.currentTimeMillis();
        try {
            JavaMailSenderImpl sender = buildSender(config);
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(config.getFromName() + " <" + config.getFromEmail() + ">");
            helper.setTo(to);
            helper.setSubject("MyMart - SMTP Test Email");
            helper.setText("<p>This is a test email from <b>MyMart</b>.</p>"
                    + "<p>If you received this, your SMTP configuration is working correctly.</p>", true);
            sender.send(message);
            return EmailTestResult.builder()
                    .success(true)
                    .message("Test email sent successfully to " + to)
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        } catch (Exception e) {
            log.warn("SMTP test failed: {}", e.getMessage());
            return EmailTestResult.builder()
                    .success(false)
                    .message("SMTP connection failed: " + e.getMessage())
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }
    }

    /**
     * Tests only the SMTP handshake (connect + EHLO) without sending mail.
     */
    public EmailTestResult testConnection() {
        SmtpConfig config = resolveEffectiveConfig();
        long start = System.currentTimeMillis();
        try {
            JavaMailSenderImpl sender = buildSender(config);
            sender.testConnection();
            return EmailTestResult.builder()
                    .success(true)
                    .message("SMTP connection successful")
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        } catch (Exception e) {
            log.warn("SMTP connection test failed: {}", e.getMessage());
            return EmailTestResult.builder()
                    .success(false)
                    .message("Connection failed: " + e.getMessage())
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }
    }

    /**
     * Resolves the effective SMTP configuration: persisted DB settings win when a
     * row exists and is enabled; otherwise environment properties are used.
     */
    public SmtpConfig resolveEffectiveConfig() {
        return repository.findFirstByOrderByIdAsc()
                .map(this::toSmtpConfig)
                .orElseGet(this::envFallbackConfig);
    }

    public boolean isEmailEnabled() {
        return resolveEffectiveConfig().isEnabled();
    }

    JavaMailSenderImpl buildSender(SmtpConfig config) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(config.getHost());
        sender.setPort(config.getPort());
        sender.setUsername(config.getUsername());
        sender.setPassword(config.getPassword());

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", String.valueOf(config.isAuthEnabled()));
        props.put("mail.smtp.starttls.enable", String.valueOf(config.isStarttlsEnabled()));
        props.put("mail.smtp.ssl.enable", String.valueOf(config.isSslEnabled()));
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");
        return sender;
    }

    private SmtpConfig toSmtpConfig(EmailSettings settings) {
        String password = null;
        if (settings.getSmtpPasswordEncrypted() != null && !settings.getSmtpPasswordEncrypted().isBlank()) {
            try {
                password = cryptoService.decrypt(settings.getSmtpPasswordEncrypted());
            } catch (Exception e) {
                log.warn("Failed to decrypt stored SMTP password; falling back to env credentials");
                return envFallbackConfig();
            }
        }
        return SmtpConfig.builder()
                .host(settings.getSmtpHost())
                .port(settings.getSmtpPort())
                .username(settings.getSmtpUsername())
                .password(password)
                .fromEmail(settings.getSenderEmail())
                .fromName(settings.getSenderName())
                .authEnabled(settings.isAuthEnabled())
                .starttlsEnabled(settings.isStarttlsEnabled())
                .sslEnabled(settings.isSslEnabled())
                .enabled(settings.isEnabled())
                .fromDatabase(true)
                .build();
    }

    private SmtpConfig envFallbackConfig() {
        return SmtpConfig.builder()
                .host(envHost)
                .port(envPort)
                .username(envUsername)
                .password(envPassword)
                .fromEmail(envFromEmail)
                .fromName(envFromName)
                .authEnabled(envAuth)
                .starttlsEnabled(envStarttls)
                .sslEnabled(envSsl)
                .enabled(true)
                .fromDatabase(false)
                .build();
    }

    private EmailSettingsResponse toResponse(EmailSettings s) {
        boolean passwordSet = s.getSmtpPasswordEncrypted() != null && !s.getSmtpPasswordEncrypted().isBlank();
        return EmailSettingsResponse.builder()
                .id(s.getId())
                .smtpHost(s.getSmtpHost())
                .smtpPort(s.getSmtpPort())
                .smtpUsername(s.getSmtpUsername())
                .smtpPasswordMasked(passwordSet ? MASKED_PASSWORD : null)
                .passwordSet(passwordSet)
                .senderEmail(s.getSenderEmail())
                .senderName(s.getSenderName())
                .authEnabled(s.isAuthEnabled())
                .starttlsEnabled(s.isStarttlsEnabled())
                .sslEnabled(s.isSslEnabled())
                .enabled(s.isEnabled())
                .configured(true)
                .updatedAt(s.getUpdatedAt())
                .updatedBy(s.getUpdatedBy())
                .build();
    }

    private EmailSettingsResponse envFallbackResponse() {
        SmtpConfig env = envFallbackConfig();
        return EmailSettingsResponse.builder()
                .smtpHost(env.getHost())
                .smtpPort(env.getPort())
                .smtpUsername(env.getUsername())
                .smtpPasswordMasked(env.getPassword() != null && !env.getPassword().isBlank() ? MASKED_PASSWORD : null)
                .passwordSet(env.getPassword() != null && !env.getPassword().isBlank())
                .senderEmail(env.getFromEmail())
                .senderName(env.getFromName())
                .authEnabled(env.isAuthEnabled())
                .starttlsEnabled(env.isStarttlsEnabled())
                .sslEnabled(env.isSslEnabled())
                .enabled(env.isEnabled())
                .configured(false)
                .build();
    }
}
