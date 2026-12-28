package com.mymart.inventory.internal;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import com.mymart.inventory.client.dto.ProductSummary;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * In-process replacement for the former Feign ProductClient used by
 * inventory-service. Stock reads/writes now happen directly against the
 * products table inside catalog-service.
 */
@Component
@RequiredArgsConstructor
public class ProductStockAdapter {

    private final ProductRepository productRepository;

    public ApiResponse<ProductSummary> getProduct(Long productId) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return ApiResponse.success(toSummary(p));
    }

    public ApiResponse<List<ProductSummary>> getLowStock(int threshold, Integer limit) {
        int size = limit != null ? Math.min(Math.max(limit, 1), 100) : 50;
        List<ProductSummary> products = productRepository
                .findLowStock(threshold, PageRequest.of(0, size))
                .stream()
                .map(this::toSummary)
                .toList();
        return ApiResponse.success(products);
    }

    public ApiResponse<Map<String, Object>> incrementStock(Long productId, Map<String, Integer> body) {
        int quantity = body.getOrDefault("quantity", 0);
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be positive");
        }
        productRepository.incrementStock(productId, quantity);
        Product p = productRepository.findById(productId).orElseThrow();
        return ApiResponse.success(Map.of("productId", p.getId(), "stockQuantity", p.getStockQuantity()));
    }

    public ApiResponse<Map<String, Object>> decrementStock(Long productId, Map<String, Integer> body) {
        int quantity = body.getOrDefault("quantity", 0);
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be positive");
        }
        int updated = productRepository.decrementStock(productId, quantity);
        if (updated == 0) {
            throw new com.mymart.common.exception.InsufficientStockException(
                    "Insufficient stock for product " + productId);
        }
        Product p = productRepository.findById(productId).orElseThrow();
        return ApiResponse.success(Map.of("productId", p.getId(), "stockQuantity", p.getStockQuantity()));
    }

    private ProductSummary toSummary(Product p) {
        return ProductSummary.builder()
                .id(p.getId())
                .name(p.getName())
                .slug(p.getSlug())
                .sku(p.getSku())
                .categoryId(p.getCategoryId())
                .brand(p.getBrand())
                .price(p.getPrice())
                .originalPrice(p.getOriginalPrice())
                .stockQuantity(p.getStockQuantity())
                .images(p.getImages())
                .status(p.getStatus())
                .build();
    }
}
