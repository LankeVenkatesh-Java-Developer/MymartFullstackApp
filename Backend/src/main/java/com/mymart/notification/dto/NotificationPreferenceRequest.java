package com.mymart.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreferenceRequest {

    private Boolean emailNotifications;
    private Boolean smsNotifications;
    private Boolean whatsappNotifications;
    private Boolean pushNotifications;
    private Boolean orderUpdates;
    private Boolean promotionalEmails;
}
