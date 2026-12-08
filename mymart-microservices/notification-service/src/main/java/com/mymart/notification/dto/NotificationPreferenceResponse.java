package com.mymart.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreferenceResponse {

    private boolean emailNotifications;
    private boolean smsNotifications;
    private boolean whatsappNotifications;
    private boolean pushNotifications;
    private boolean orderUpdates;
    private boolean promotionalEmails;
}
