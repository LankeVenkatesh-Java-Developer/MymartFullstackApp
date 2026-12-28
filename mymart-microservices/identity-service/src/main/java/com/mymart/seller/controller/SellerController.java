package com.mymart.seller.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.seller.dto.SellerProfileResponse;
import com.mymart.seller.dto.SellerRegisterRequest;
import com.mymart.seller.service.SellerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sellers")
@RequiredArgsConstructor
@Tag(name = "Sellers", description = "Seller registration and profile management")
public class SellerController {

    private final SellerService sellerService;

    @PostMapping("/register")
    @Operation(summary = "Register a new seller account (public)")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> register(
            @Valid @RequestBody SellerRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Seller registration submitted for approval",
                        sellerService.register(request)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('SELLER')")
    @Operation(summary = "Get the current seller's profile")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getMyProfile()));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('SELLER')")
    @Operation(summary = "Update the current seller's profile")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> updateMyProfile(
            @Valid @RequestBody SellerRegisterRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Seller profile updated",
                sellerService.updateMyProfile(request)));
    }
}
