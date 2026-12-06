package com.mymart.email.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailSettingsRequest {

    @NotBlank(message = "SMTP host is required")
    @Size(max = 255)
    private String smtpHost;

    @NotNull(message = "SMTP port is required")
    @Min(value = 1, message = "SMTP port must be between 1 and 65535")
    @Max(value = 65535, message = "SMTP port must be between 1 and 65535")
    private Integer smtpPort;

    @NotBlank(message = "SMTP username is required")
    @Size(max = 255)
    private String smtpUsername;

    /**
     * Write-only. Leave blank to keep the existing stored password.
     */
    @Size(max = 500)
    private String smtpPassword;

    @NotBlank(message = "Sender email is required")
    @Email(message = "Sender email must be a valid email address")
    @Size(max = 255)
    private String senderEmail;

    @NotBlank(message = "Sender display name is required")
    @Size(max = 255)
    private String senderName;

    @NotNull(message = "SMTP authentication setting is required")
    private Boolean authEnabled;

    @NotNull(message = "TLS/STARTTLS setting is required")
    private Boolean starttlsEnabled;

    @NotNull(message = "SSL setting is required")
    private Boolean sslEnabled;

    @NotNull(message = "Enabled flag is required")
    private Boolean enabled;
}
