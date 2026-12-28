package com.mymart.product.controller;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.response.ApiResponse;
import com.mymart.product.storage.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Generic admin image upload endpoint backed by the product-service storage provider.
 * Used for category images and other catalog assets that do not belong to a product row.
 */
@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
@Tag(name = "Uploads", description = "Admin image uploads")
public class UploadController {

    private static final Set<String> ALLOWED_DIRECTORIES = Set.of("products", "categories", "banners", "misc");

    private final StorageService storageService;

    @PostMapping("/images")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Upload one or more images (admin)")
    public ResponseEntity<ApiResponse<List<String>>> uploadImages(
            @RequestParam(defaultValue = "misc") String directory,
            @RequestParam(required = false) MultipartFile file,
            @RequestParam(required = false) MultipartFile[] files) throws Exception {
        String safeDirectory = validateDirectory(directory);
        List<MultipartFile> uploads = new ArrayList<>();
        if (file != null && !file.isEmpty()) {
            uploads.add(file);
        }
        if (files != null) {
            for (MultipartFile f : files) {
                if (f != null && !f.isEmpty()) {
                    uploads.add(f);
                }
            }
        }
        if (uploads.isEmpty()) {
            throw new BadRequestException("At least one image file is required");
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile upload : uploads) {
            urls.add(storageService.upload(upload, safeDirectory));
        }
        return ResponseEntity.ok(ApiResponse.success("Images uploaded successfully", urls));
    }

    private String validateDirectory(String directory) {
        String normalized = directory == null ? "misc" : directory.trim().toLowerCase();
        if (!normalized.matches("[a-z0-9_-]+") || !ALLOWED_DIRECTORIES.contains(normalized)) {
            throw new BadRequestException("Invalid upload directory");
        }
        return normalized;
    }
}
