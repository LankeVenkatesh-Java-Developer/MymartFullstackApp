package com.mymart.wishlist.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.product.dto.ProductResponse;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import com.mymart.product.service.ProductService;
import com.mymart.user.entity.User;
import com.mymart.wishlist.dto.WishlistResponse;
import com.mymart.wishlist.entity.WishlistItem;
import com.mymart.wishlist.repository.WishlistItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WishlistService {

    private final WishlistItemRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public List<WishlistResponse> getWishlist() {
        Long userId = SecurityUtils.getCurrentUserId();
        return wishlistRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public Map<String, Object> getWishlistIds() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Long> ids = wishlistRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(w -> w.getProduct().getId())
                .toList();
        return Map.of("productIds", ids);
    }

    @Transactional
    public WishlistResponse addToWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (wishlistRepository.existsByUser_IdAndProduct_Id(userId, productId)) {
            throw new BadRequestException("Product is already in your wishlist");
        }
        User user = SecurityUtils.getCurrentUser();
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new BadRequestException("Product is not available");
        }
        WishlistItem item = wishlistRepository.save(WishlistItem.builder()
                .user(user)
                .product(product)
                .build());
        return toResponse(item);
    }

    @Transactional
    public void removeFromWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
    }

    @Transactional
    public void toggleWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (wishlistRepository.existsByUser_IdAndProduct_Id(userId, productId)) {
            wishlistRepository.deleteByUserIdAndProductId(userId, productId);
        } else {
            addToWishlist(productId);
        }
    }

    public boolean isInWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return wishlistRepository.existsByUser_IdAndProduct_Id(userId, productId);
    }

    private WishlistResponse toResponse(WishlistItem item) {
        ProductResponse product = productService.toResponse(item.getProduct());
        return WishlistResponse.builder()
                .id(item.getId())
                .productId(item.getProduct().getId())
                .product(product)
                .createdAt(item.getCreatedAt())
                .build();
    }
}
