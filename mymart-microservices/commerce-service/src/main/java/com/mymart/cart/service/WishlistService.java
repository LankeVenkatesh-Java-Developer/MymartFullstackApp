package com.mymart.cart.service;

import com.mymart.cart.client.ProductClient;
import com.mymart.cart.client.dto.ProductSummary;
import com.mymart.cart.dto.ProductResponse;
import com.mymart.cart.dto.WishlistResponse;
import com.mymart.cart.entity.WishlistItem;
import com.mymart.cart.repository.WishlistItemRepository;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WishlistService {

    private final WishlistItemRepository wishlistRepository;
    private final ProductClient productClient;

    public List<WishlistResponse> getWishlist() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<WishlistItem> items = wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId);
        Map<Long, ProductSummary> products = getProducts(items);
        return items.stream()
                .filter(i -> products.containsKey(i.getProductId()))
                .map(i -> toResponse(i, products.get(i.getProductId())))
                .toList();
    }

    public Map<String, Object> getWishlistIds() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Long> ids = wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(WishlistItem::getProductId)
                .toList();
        return Map.of("productIds", ids);
    }

    @Transactional
    public WishlistResponse addToWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
            throw new BadRequestException("Product is already in your wishlist");
        }
        ProductSummary product = getProduct(productId);
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new BadRequestException("Product is not available");
        }
        WishlistItem item = wishlistRepository.save(WishlistItem.builder()
                .userId(userId)
                .productId(productId)
                .build());
        return toResponse(item, product);
    }

    @Transactional
    public void removeFromWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
    }

    @Transactional
    public void toggleWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
            wishlistRepository.deleteByUserIdAndProductId(userId, productId);
        } else {
            addToWishlist(productId);
        }
    }

    public boolean isInWishlist(Long productId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return wishlistRepository.existsByUserIdAndProductId(userId, productId);
    }

    private ProductSummary getProduct(Long productId) {
        var response = productClient.getProduct(productId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ResourceNotFoundException("Product not found");
        }
        return response.getData();
    }

    private Map<Long, ProductSummary> getProducts(List<WishlistItem> items) {
        List<Long> ids = items.stream().map(WishlistItem::getProductId).distinct().toList();
        if (ids.isEmpty()) return Map.of();
        var response = productClient.getProductsByIds(ids);
        Map<Long, ProductSummary> map = new HashMap<>();
        if (response != null && response.isSuccess() && response.getData() != null) {
            for (ProductSummary p : response.getData()) {
                map.put(p.getId(), p);
            }
        }
        return map;
    }

    private WishlistResponse toResponse(WishlistItem item, ProductSummary product) {
        return WishlistResponse.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .product(ProductResponse.fromSummary(product))
                .createdAt(item.getCreatedAt())
                .build();
    }
}
