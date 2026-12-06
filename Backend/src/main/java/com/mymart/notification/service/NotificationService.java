package com.mymart.notification.service;

import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.notification.dto.*;
import com.mymart.notification.entity.Notification;
import com.mymart.notification.entity.NotificationPreference;
import com.mymart.notification.repository.NotificationPreferenceRepository;
import com.mymart.notification.repository.NotificationRepository;
import com.mymart.user.entity.User;
import com.mymart.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    @Transactional
    public void createNotification(Long userId, String type, String title, String message, String referenceId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return;

        Notification notification = Notification.builder()
                .user(user)
                .type(type)
                .title(title)
                .message(message)
                .channel("IN_APP")
                .read(false)
                .referenceId(referenceId)
                .build();
        notificationRepository.save(notification);

        // Async external channels - failures must not affect the committed transaction
        sendExternalNotificationsAsync(user, type, title, message);
    }

    /**
     * External channels for in-app notifications. Email is intentionally NOT sent
     * here - all customer-facing emails go through EmailService with branded HTML
     * templates (welcome, verification, orders, payments, shipping, delivery).
     */
    @Async("notificationExecutor")
    public void sendExternalNotificationsAsync(User user, String type, String title, String message) {
        try {
            NotificationPreference prefs = preferenceRepository.findByUser_Id(user.getId()).orElse(null);
            if (prefs != null && prefs.isWhatsappEnabled()) {
                log.info("[WHATSAPP] Notification for {}: {} - {}", user.getMobile(), title, message);
            }
        } catch (Exception e) {
            log.error("Failed to send external notification to user {}: {}", user.getId(), e.getMessage());
        }
    }

    public PageResponse<NotificationResponse> getNotifications(Boolean read, int page, int limit) {
        Long userId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Notification> result = read != null
                ? notificationRepository.findByUser_IdAndReadOrderByCreatedAtDesc(userId, read, pageable)
                : notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public Map<String, Long> getUnreadCount() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Map.of("count", notificationRepository.countByUser_IdAndReadFalse(userId));
    }

    @Transactional
    public void markAsRead(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(userId)) {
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
        if (!notification.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Notification not found");
        }
        notificationRepository.delete(notification);
    }

    @Transactional
    public NotificationPreferenceResponse getPreferences() {
        Long userId = SecurityUtils.getCurrentUserId();
        NotificationPreference prefs = preferenceRepository.findByUser_Id(userId)
                .orElseGet(() -> createDefaultPreferences(userId));
        return toPreferenceResponse(prefs);
    }

    @Transactional
    public NotificationPreferenceResponse updatePreferences(NotificationPreferenceRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        NotificationPreference prefs = preferenceRepository.findByUser_Id(userId)
                .orElseGet(() -> createDefaultPreferences(userId));

        if (request.getEmailNotifications() != null) prefs.setEmailEnabled(request.getEmailNotifications());
        if (request.getSmsNotifications() != null) prefs.setSmsEnabled(request.getSmsNotifications());
        if (request.getWhatsappNotifications() != null) prefs.setWhatsappEnabled(request.getWhatsappNotifications());
        if (request.getPushNotifications() != null) prefs.setPushEnabled(request.getPushNotifications());
        if (request.getOrderUpdates() != null) prefs.setOrderUpdates(request.getOrderUpdates());
        if (request.getPromotionalEmails() != null) prefs.setPromotional(request.getPromotionalEmails());

        return toPreferenceResponse(preferenceRepository.save(prefs));
    }

    private NotificationPreference createDefaultPreferences(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        NotificationPreference prefs = NotificationPreference.builder()
                .user(user)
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
