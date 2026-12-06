package com.mymart.email.config;

import com.mymart.email.entity.EmailSettings;
import com.mymart.email.repository.EmailSettingsRepository;
import com.mymart.email.service.EmailCryptoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/**
 * Mail configuration. Provides a fallback {@link JavaMailSender} bean built from
 * environment-backed {@code spring.mail.*} properties. Runtime sends go through
 * {@code EmailServiceImpl}, which resolves the effective SMTP config per send
 * (database settings first, environment fallback second) so admin changes apply
 * without a restart.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class MailConfig {

    private final EmailSettingsRepository emailSettingsRepository;
    private final EmailCryptoService emailCryptoService;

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

    /**
     * Fallback sender used by any component that injects JavaMailSender directly.
     * Reflects environment configuration at startup; DB-driven sends use
     * EmailServiceImpl instead.
     */
    @Bean
    public JavaMailSender javaMailSender() {
        SmtpConfig config = resolveEffectiveConfig();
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

    /**
     * Resolves the effective SMTP configuration: persisted DB settings win when a
     * row exists and is enabled; otherwise environment properties are used.
     */
    public SmtpConfig resolveEffectiveConfig() {
        return emailSettingsRepository.findFirstByOrderByIdAsc()
                .map(this::toSmtpConfig)
                .orElseGet(this::envFallbackConfig);
    }

    private SmtpConfig toSmtpConfig(EmailSettings settings) {
        String password = null;
        if (settings.getSmtpPasswordEncrypted() != null && !settings.getSmtpPasswordEncrypted().isBlank()) {
            try {
                password = emailCryptoService.decrypt(settings.getSmtpPasswordEncrypted());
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
}
