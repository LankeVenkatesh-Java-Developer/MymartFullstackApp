package com.mymart.content.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.content.dto.*;
import com.mymart.content.entity.Announcement;
import com.mymart.content.entity.Banner;
import com.mymart.content.repository.AnnouncementRepository;
import com.mymart.content.repository.BannerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ContentService {

    private static final Set<String> ANNOUNCEMENT_CATEGORIES =
            Set.of("GENERAL", "PROMOTIONAL", "IMPORTANT", "DELIVERY", "PLATFORM");

    private final BannerRepository bannerRepository;
    private final AnnouncementRepository announcementRepository;

    // ------------------------------------------------------------------
    // Public reads (active + within display window)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<BannerResponse> getActiveBanners() {
        LocalDateTime now = LocalDateTime.now();
        return bannerRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc().stream()
                .filter(b -> isWithinWindow(b.getStartDate(), b.getEndDate(), now))
                .map(this::toBannerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getActiveAnnouncements() {
        LocalDateTime now = LocalDateTime.now();
        return announcementRepository.findByActiveTrueOrderByPriorityDescIdAsc().stream()
                .filter(a -> isWithinWindow(a.getStartDate(), a.getEndDate(), now))
                .map(this::toAnnouncementResponse)
                .toList();
    }

    // ------------------------------------------------------------------
    // Admin: banners
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<BannerResponse> getAllBanners() {
        return bannerRepository.findAll().stream()
                .sorted((a, b) -> Integer.compare(a.getDisplayOrder(), b.getDisplayOrder()))
                .map(this::toBannerResponse)
                .toList();
    }

    @Transactional
    public BannerResponse createBanner(BannerRequest request) {
        Banner banner = Banner.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .imageUrl(request.getImageUrl().trim())
                .redirectUrl(request.getRedirectUrl())
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() != null ? request.getActive() : true)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        validateWindow(banner.getStartDate(), banner.getEndDate());
        return toBannerResponse(bannerRepository.save(banner));
    }

    @Transactional
    public BannerResponse updateBanner(Long id, BannerRequest request) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner not found"));
        banner.setTitle(request.getTitle().trim());
        banner.setDescription(request.getDescription());
        banner.setImageUrl(request.getImageUrl().trim());
        banner.setRedirectUrl(request.getRedirectUrl());
        if (request.getDisplayOrder() != null) banner.setDisplayOrder(request.getDisplayOrder());
        if (request.getActive() != null) banner.setActive(request.getActive());
        banner.setStartDate(request.getStartDate());
        banner.setEndDate(request.getEndDate());
        validateWindow(banner.getStartDate(), banner.getEndDate());
        return toBannerResponse(bannerRepository.save(banner));
    }

    @Transactional
    public void deleteBanner(Long id) {
        if (!bannerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Banner not found");
        }
        bannerRepository.deleteById(id);
    }

    @Transactional
    public BannerResponse setBannerActive(Long id, boolean active) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner not found"));
        banner.setActive(active);
        return toBannerResponse(bannerRepository.save(banner));
    }

    // ------------------------------------------------------------------
    // Admin: announcements
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAllAnnouncements() {
        return announcementRepository.findAll().stream()
                .sorted((a, b) -> Integer.compare(b.getPriority(), a.getPriority()))
                .map(this::toAnnouncementResponse)
                .toList();
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(AnnouncementRequest request) {
        Announcement announcement = Announcement.builder()
                .title(request.getTitle().trim())
                .message(request.getMessage().trim())
                .category(normalizeCategory(request.getCategory()))
                .priority(request.getPriority() != null ? request.getPriority() : 0)
                .redirectUrl(request.getRedirectUrl())
                .active(request.getActive() != null ? request.getActive() : true)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        validateWindow(announcement.getStartDate(), announcement.getEndDate());
        return toAnnouncementResponse(announcementRepository.save(announcement));
    }

    @Transactional
    public AnnouncementResponse updateAnnouncement(Long id, AnnouncementRequest request) {
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        announcement.setTitle(request.getTitle().trim());
        announcement.setMessage(request.getMessage().trim());
        announcement.setCategory(normalizeCategory(request.getCategory()));
        if (request.getPriority() != null) announcement.setPriority(request.getPriority());
        announcement.setRedirectUrl(request.getRedirectUrl());
        if (request.getActive() != null) announcement.setActive(request.getActive());
        announcement.setStartDate(request.getStartDate());
        announcement.setEndDate(request.getEndDate());
        validateWindow(announcement.getStartDate(), announcement.getEndDate());
        return toAnnouncementResponse(announcementRepository.save(announcement));
    }

    @Transactional
    public void deleteAnnouncement(Long id) {
        if (!announcementRepository.existsById(id)) {
            throw new ResourceNotFoundException("Announcement not found");
        }
        announcementRepository.deleteById(id);
    }

    @Transactional
    public AnnouncementResponse setAnnouncementActive(Long id, boolean active) {
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        announcement.setActive(active);
        return toAnnouncementResponse(announcementRepository.save(announcement));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean isWithinWindow(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (start != null && now.isBefore(start)) return false;
        if (end != null && now.isAfter(end)) return false;
        return true;
    }

    private void validateWindow(LocalDateTime start, LocalDateTime end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BadRequestException("End date must be after start date");
        }
    }

    private String normalizeCategory(String category) {
        String normalized = category == null ? "GENERAL" : category.trim().toUpperCase();
        if (!ANNOUNCEMENT_CATEGORIES.contains(normalized)) {
            throw new BadRequestException("Invalid category. Allowed: " + ANNOUNCEMENT_CATEGORIES);
        }
        return normalized;
    }

    private BannerResponse toBannerResponse(Banner b) {
        return BannerResponse.builder()
                .id(b.getId())
                .title(b.getTitle())
                .description(b.getDescription())
                .imageUrl(b.getImageUrl())
                .redirectUrl(b.getRedirectUrl())
                .displayOrder(b.getDisplayOrder())
                .active(b.isActive())
                .startDate(b.getStartDate())
                .endDate(b.getEndDate())
                .createdAt(b.getCreatedAt())
                .updatedAt(b.getUpdatedAt())
                .build();
    }

    private AnnouncementResponse toAnnouncementResponse(Announcement a) {
        return AnnouncementResponse.builder()
                .id(a.getId())
                .title(a.getTitle())
                .message(a.getMessage())
                .category(a.getCategory())
                .priority(a.getPriority())
                .redirectUrl(a.getRedirectUrl())
                .active(a.isActive())
                .startDate(a.getStartDate())
                .endDate(a.getEndDate())
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}
