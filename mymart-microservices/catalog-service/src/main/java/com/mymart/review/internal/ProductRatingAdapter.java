package com.mymart.review.internal;

import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * In-process replacement for the former Feign ProductClient used by
 * review-service. Product existence checks and rating aggregate updates now
 * happen directly against the products table inside catalog-service.
 */
@Component
@RequiredArgsConstructor
public class ProductRatingAdapter {

    private final ProductRepository productRepository;

    public ApiResponse<Map<String, Object>> getProduct(Long productId) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return ApiResponse.success(Map.of(
                "id", p.getId(),
                "name", p.getName() != null ? p.getName() : "",
                "status", p.getStatus() != null ? p.getStatus() : ""));
    }

    public ApiResponse<Map<String, Object>> updateRating(Long productId, Map<String, Object> body) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        Object avg = body.get("average");
        Object count = body.get("count");
        if (avg instanceof Number) {
            p.setRating(BigDecimal.valueOf(((Number) avg).doubleValue())
                    .setScale(1, RoundingMode.HALF_UP));
        }
        if (count instanceof Number) {
            p.setReviewCount(((Number) count).intValue());
        }
        productRepository.save(p);
        return ApiResponse.success(Map.of(
                "productId", p.getId(),
                "rating", p.getRating(),
                "reviewCount", p.getReviewCount()));
    }
}
