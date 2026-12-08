package com.mymart.notification.service;

import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.notification.dto.*;
import com.mymart.notification.entity.Notification;
import com.mymart.notification.entity.NotificationPreference;
import com.mymart.notification.repository.NotificationPreferenceRepository;
import com.mymart.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;

    /**
     * Creates an in-app notification. Called by the Kafka consumer for
     * notification-events published by other services.
     */
    @Transactional
    public void createNotification(Long userId, String type, String title, String message, String referenceId) {
        if (userId == null) return;
        notificationRepository.save(Notification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .message(message)
                .channel("IN_APP")
                .read(false)
                .referenceId(referenceId)
                .build());
        if (preferenceRepository.findByUserId(userId)
                .map(NotificationPreference::isWhatsappEnabled).orElse(false)) {
            log.info("[WHATSAPP] Notification for user {}: {} - {}", userId, title, message);
        }
    }

    public PageResponse<NotificationResponse> getNotifications(Boolean read, int page, int limit) {
        Long userId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Notification> result = read != null
                ? notificationRepository.findByUserIdAndReadOrderByCreatedAtDesc(userId, read, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public Map<String, Long> getUnreadCount() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Map.of("count", notificationRepository.countByUserIdAndReadFalse(userId));
    }

    @Transactional
    public void markAsRead(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Notification not found");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead() {
        notificationRepository.markAllReadByUserId(SecurityUtils.getCurrentUserId());
    }

    @Transactional
    public void deleteNotification(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Notification not found");
        }
        notificationRepository.delete(notification);
    }

    @Transactional
    public NotificationPreferenceResponse getPreferences() {
        Long userId = SecurityUtils.getCurrentUserId();
        NotificationPreference prefs = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultPreferences(userId));
        return toPreferenceResponse(prefs);
    }

    @Transactional
    public NotificationPreferenceResponse updatePreferences(NotificationPreferenceRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        NotificationPreference prefs = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultPreferences(userId));

        if (request.getEmailNotifications() != null) prefs.setEmailEnabled(request.getEmailNotifications());
        if (request.getSmsNotifications() != null) prefs.setSmsEnabled(request.getSmsNotifications());
        if (request.getWhatsappNotifications() != null) prefs.setWhatsappEnabled(request.getWhatsappNotifications());
        if (request.getPushNotifications() != null) prefs.setPushEnabled(request.getPushNotifications());
        if (request.getOrderUpdates() != null) prefs.setOrderUpdates(request.getOrderUpdates());
        if (request.getPromotionalEmails() != null) prefs.setPromotional(request.getPromotionalEmails());

        return toPreferenceResponse(preferenceRepository.save(prefs));
    }

    /** Whether the user wants order/payment emails (email enabled + order updates). */
    public boolean wantsOrderEmails(Long userId) {
        if (userId == null) return false;
        return preferenceRepository.findByUserId(userId)
                .map(p -> p.isEmailEnabled() && p.isOrderUpdates())
                .orElse(true);
    }

    private NotificationPreference createDefaultPreferences(Long userId) {
        NotificationPreference prefs = NotificationPreference.builder()
                .userId(userId)
                .emailEnabled(true)
                .smsEnabled(false)
                .whatsappEnabled(false)
                .pushEnabled(true)
                .orderUpdates(true)
                .promotional(false)
                .build();
        return preferenceRepository.save(prefs);
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .type(n.getType())
                .title(n.getTitle())
                .message(n.getMessage())
                .channel(n.getChannel())
                .read(n.isRead())
                .referenceId(n.getReferenceId())
                .createdAt(n.getCreatedAt())
                .build();
    }

    private NotificationPreferenceResponse toPreferenceResponse(NotificationPreference p) {
        return NotificationPreferenceResponse.builder()
                .emailNotifications(p.isEmailEnabled())
                .smsNotifications(p.isSmsEnabled())
                .whatsappNotifications(p.isWhatsappEnabled())
                .pushNotifications(p.isPushEnabled())
                .orderUpdates(p.isOrderUpdates())
                .promotionalEmails(p.isPromotional())
                .build();
    }
}
