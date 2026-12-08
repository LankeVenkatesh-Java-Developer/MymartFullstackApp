package com.mymart.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailSettingsResponse {

    private Long id;
    private String smtpHost;
    private Integer smtpPort;
    private String smtpUsername;
    /** Never the real password - masked indicator only. */
    private String smtpPasswordMasked;
    private boolean passwordSet;
    private String senderEmail;
    private String senderName;
    private boolean authEnabled;
    private boolean starttlsEnabled;
    private boolean sslEnabled;
    private boolean enabled;
    private boolean configured;
    private LocalDateTime updatedAt;
    private String updatedBy;
}
