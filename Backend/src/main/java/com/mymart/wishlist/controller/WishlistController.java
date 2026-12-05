package com.mymart.wishlist.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.wishlist.dto.WishlistResponse;
import com.mymart.wishlist.service.WishlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
@Tag(name = "Wishlist", description = "Customer wishlist management")
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    @Operation(summary = "Get the current user's wishlist")
    public ResponseEntity<ApiResponse<List<WishlistResponse>>> getWishlist() {
        return ResponseEntity.ok(ApiResponse.success(wishlistService.getWishlist()));
    }

    @GetMapping("/ids")
    @Operation(summary = "Get wishlisted product IDs for the current user")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getWishlistIds() {
        return ResponseEntity.ok(ApiResponse.success(wishlistService.getWishlistIds()));
    }

    @PostMapping("/{productId}")
    @Operation(summary = "Add a product to the wishlist")
    public ResponseEntity<ApiResponse<WishlistResponse>> add(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success("Added to wishlist",
                wishlistService.addToWishlist(productId)));
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "Remove a product from the wishlist")
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable Long productId) {
        wishlistService.removeFromWishlist(productId);
        return ResponseEntity.ok(ApiResponse.success("Removed from wishlist"));
    }

    @PostMapping("/{productId}/toggle")
    @Operation(summary = "Toggle a product in the wishlist")
    public ResponseEntity<ApiResponse<Map<String, Object>>> toggle(@PathVariable Long productId) {
        wishlistService.toggleWishlist(productId);
        boolean wishlisted = wishlistService.isInWishlist(productId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("wishlisted", wishlisted)));
    }
}
