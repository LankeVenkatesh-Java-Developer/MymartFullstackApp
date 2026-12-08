package com.mymart.notification.config;

import lombok.Builder;
import lombok.Data;

/**
 * Resolved SMTP configuration. Either loaded from the persisted
 * {@code email_settings} row or from environment-backed spring.mail properties.
 */
@Data
@Builder
public class SmtpConfig {

    private String host;
    private int port;
    private String username;
    private String password;
    private String fromEmail;
    private String fromName;
    private boolean authEnabled;
    private boolean starttlsEnabled;
    private boolean sslEnabled;
    private boolean enabled;
    /** true when the config comes from the database, false when from env fallback */
    private boolean fromDatabase;
}
