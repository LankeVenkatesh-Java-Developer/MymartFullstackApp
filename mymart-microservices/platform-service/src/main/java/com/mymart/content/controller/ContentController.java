package com.mymart.content.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.content.dto.AnnouncementResponse;
import com.mymart.content.dto.BannerResponse;
import com.mymart.content.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public content endpoints: homepage banners and announcement ticker.
 * Only returns items that are active and within their display window.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Content", description = "Public banners and announcements")
public class ContentController {

    private final ContentService contentService;

    @GetMapping("/banners")
    @Operation(summary = "List active promotional banners for the homepage")
    public ResponseEntity<ApiResponse<List<BannerResponse>>> getBanners() {
        return ResponseEntity.ok(ApiResponse.success(contentService.getActiveBanners()));
    }

    @GetMapping("/announcements")
    @Operation(summary = "List active announcements for the ticker")
    public ResponseEntity<ApiResponse<List<AnnouncementResponse>>> getAnnouncements() {
        return ResponseEntity.ok(ApiResponse.success(contentService.getActiveAnnouncements()));
    }
}
