package com.mymart.seller.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import com.mymart.seller.dto.SellerProfileResponse;
import com.mymart.seller.dto.SellerStatusUpdateRequest;
import com.mymart.seller.service.SellerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Admin seller management: list applications, review documents, approve /
 * reject / suspend / reactivate sellers.
 */
@RestController
@RequestMapping("/api/admin/sellers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Sellers", description = "Seller application review and management")
public class AdminSellerController {

    private final SellerService sellerService;

    @GetMapping
    @Operation(summary = "List sellers with optional status/search filters")
    public ResponseEntity<ApiResponse<PageResponse<SellerProfileResponse>>> getSellers(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                sellerService.getSellers(status, search, page, limit)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get seller details by ID")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> getSeller(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getSellerById(id)));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update seller status (APPROVED/REJECTED/SUSPENDED)")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> updateStatus(
            @PathVariable Long id, @Valid @RequestBody SellerStatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Seller status updated",
                sellerService.updateSellerStatus(id, request)));
    }
}
