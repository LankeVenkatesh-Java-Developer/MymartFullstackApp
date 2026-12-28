package com.mymart.content.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.content.dto.*;
import com.mymart.content.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin management of homepage banners and announcement ticker items.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Content", description = "Banner and announcement management")
public class AdminContentController {

    private final ContentService contentService;

    // ---------------- Banners ----------------

    @GetMapping("/banners")
    @Operation(summary = "List all banners (admin)")
    public ResponseEntity<ApiResponse<List<BannerResponse>>> listBanners() {
        return ResponseEntity.ok(ApiResponse.success(contentService.getAllBanners()));
    }

    @PostMapping("/banners")
    @Operation(summary = "Create a banner")
    public ResponseEntity<ApiResponse<BannerResponse>> createBanner(@Valid @RequestBody BannerRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Banner created", contentService.createBanner(request)));
    }

    @PutMapping("/banners/{id}")
    @Operation(summary = "Update a banner")
    public ResponseEntity<ApiResponse<BannerResponse>> updateBanner(@PathVariable Long id,
                                                                    @Valid @RequestBody BannerRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Banner updated", contentService.updateBanner(id, request)));
    }

    @PatchMapping("/banners/{id}/status")
    @Operation(summary = "Activate or deactivate a banner")
    public ResponseEntity<ApiResponse<BannerResponse>> setBannerStatus(@PathVariable Long id,
                                                                       @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(ApiResponse.success("Banner status updated",
                contentService.setBannerActive(id, Boolean.TRUE.equals(body.get("active")))));
    }

    @DeleteMapping("/banners/{id}")
    @Operation(summary = "Delete a banner")
    public ResponseEntity<ApiResponse<Void>> deleteBanner(@PathVariable Long id) {
        contentService.deleteBanner(id);
        return ResponseEntity.ok(ApiResponse.success("Banner deleted"));
    }

    // ---------------- Announcements ----------------

    @GetMapping("/announcements")
    @Operation(summary = "List all announcements (admin)")
    public ResponseEntity<ApiResponse<List<AnnouncementResponse>>> listAnnouncements() {
        return ResponseEntity.ok(ApiResponse.success(contentService.getAllAnnouncements()));
    }

    @PostMapping("/announcements")
    @Operation(summary = "Create an announcement")
    public ResponseEntity<ApiResponse<AnnouncementResponse>> createAnnouncement(
            @Valid @RequestBody AnnouncementRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Announcement created",
                contentService.createAnnouncement(request)));
    }

    @PutMapping("/announcements/{id}")
    @Operation(summary = "Update an announcement")
    public ResponseEntity<ApiResponse<AnnouncementResponse>> updateAnnouncement(@PathVariable Long id,
                                                                                @Valid @RequestBody AnnouncementRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Announcement updated",
                contentService.updateAnnouncement(id, request)));
    }

    @PatchMapping("/announcements/{id}/status")
    @Operation(summary = "Activate or deactivate an announcement")
    public ResponseEntity<ApiResponse<AnnouncementResponse>> setAnnouncementStatus(@PathVariable Long id,
                                                                                    @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(ApiResponse.success("Announcement status updated",
                contentService.setAnnouncementActive(id, Boolean.TRUE.equals(body.get("active")))));
    }

    @DeleteMapping("/announcements/{id}")
    @Operation(summary = "Delete an announcement")
    public ResponseEntity<ApiResponse<Void>> deleteAnnouncement(@PathVariable Long id) {
        contentService.deleteAnnouncement(id);
        return ResponseEntity.ok(ApiResponse.success("Announcement deleted"));
    }
}
