package com.mymart.product.controller;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import com.mymart.product.client.dto.ProductSummary;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Internal service-to-service endpoints (not routed by the API gateway).
 * Used by cart-service, order-service, inventory-service etc. via Feign.
 */
@RestController
@RequestMapping("/internal/products")
@RequiredArgsConstructor
@Tag(name = "Internal Products", description = "Service-to-service product lookups and stock operations")
public class InternalProductController {

    private final ProductRepository productRepository;

    @GetMapping
    @Operation(summary = "Paginated product list with filters (internal, e.g. reports)")
    public ResponseEntity<ApiResponse<PageResponse<ProductSummary>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(limit, 1), 500),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        List<Long> categoryIds = categoryId != null ? List.of(categoryId) : null;
        Page<Product> result = productRepository.search(
                (status == null || status.isBlank()) ? null : status.toUpperCase(),
                categoryIds, null, null, null, null, null,
                (search == null || search.isBlank()) ? null : search.trim(), pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.of(result, this::toSummary)));
    }

    @GetMapping("/count")
    @Operation(summary = "Count products by category (internal)")
    public ResponseEntity<ApiResponse<Map<String, Long>>> countByCategory(@RequestParam Long categoryId) {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("count", productRepository.countByCategoryId(categoryId))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product summary by ID (internal)")
    public ResponseEntity<ApiResponse<ProductSummary>> getById(@PathVariable Long id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return ResponseEntity.ok(ApiResponse.success(toSummary(p)));
    }

    @GetMapping("/by-ids")
    @Operation(summary = "Get multiple product summaries by IDs (internal)")
    public ResponseEntity<ApiResponse<List<ProductSummary>>> getByIds(@RequestParam List<Long> ids) {
        List<ProductSummary> products = productRepository.findAllById(ids).stream()
                .map(this::toSummary)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @GetMapping("/prices")
    @Operation(summary = "Get id->price map for products (internal)")
    public ResponseEntity<ApiResponse<Map<Long, java.math.BigDecimal>>> getPrices(@RequestParam List<Long> ids) {
        Map<Long, java.math.BigDecimal> prices = productRepository.findAllById(ids).stream()
                .collect(java.util.stream.Collectors.toMap(Product::getId, Product::getPrice));
        return ResponseEntity.ok(ApiResponse.success(prices));
    }

    @GetMapping("/{id}/stock")
    @Operation(summary = "Get stock quantity for a product (internal)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStock(@PathVariable Long id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "productId", p.getId(),
                "stockQuantity", p.getStockQuantity(),
                "inStock", p.isInStock())));
    }

    @PostMapping("/{id}/stock/decrement")
    @Transactional
    @Operation(summary = "Decrement product stock atomically (internal)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> decrementStock(
            @PathVariable Long id, @RequestBody Map<String, Integer> body) {
        int quantity = body.getOrDefault("quantity", 0);
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be positive");
        }
        int updated = productRepository.decrementStock(id, quantity);
        if (updated == 0) {
            throw new com.mymart.common.exception.InsufficientStockException(
                    "Insufficient stock for product " + id);
        }
        Product p = productRepository.findById(id).orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "productId", p.getId(),
                "stockQuantity", p.getStockQuantity())));
    }

    @PostMapping("/{id}/stock/increment")
    @Transactional
    @Operation(summary = "Increment product stock (internal, e.g. order cancellation)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> incrementStock(
            @PathVariable Long id, @RequestBody Map<String, Integer> body) {
        int quantity = body.getOrDefault("quantity", 0);
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be positive");
        }
        productRepository.incrementStock(id, quantity);
        Product p = productRepository.findById(id).orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "productId", p.getId(),
                "stockQuantity", p.getStockQuantity())));
    }

    @GetMapping("/low-stock")
    @Operation(summary = "List products at or below stock threshold (internal)")
    public ResponseEntity<ApiResponse<List<ProductSummary>>> getLowStock(
            @RequestParam(defaultValue = "5") int threshold,
            @RequestParam(required = false) Integer limit) {
        int size = limit != null ? Math.min(Math.max(limit, 1), 100) : 50;
        List<ProductSummary> products = productRepository
                .findLowStock(threshold, org.springframework.data.domain.PageRequest.of(0, size))
                .stream()
                .map(this::toSummary)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @PutMapping("/{id}/rating")
    @Transactional
    @Operation(summary = "Update product rating aggregate (internal, called by review-service)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateRating(
            @PathVariable Long id, @RequestBody Map<String, Object> body) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        Object avg = body.get("average");
        Object count = body.get("count");
        if (avg instanceof Number) {
            p.setRating(java.math.BigDecimal.valueOf(((Number) avg).doubleValue())
                    .setScale(1, java.math.RoundingMode.HALF_UP));
        }
        if (count instanceof Number) {
            p.setReviewCount(((Number) count).intValue());
        }
        productRepository.save(p);
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "productId", p.getId(),
                "rating", p.getRating(),
                "reviewCount", p.getReviewCount())));
    }

    // ------------------------------------------------------------------
    // Admin dashboard aggregates (consumed by admin-service)
    // ------------------------------------------------------------------

    @GetMapping("/stats")
    @Operation(summary = "Product dashboard stats (internal)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats() {
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "totalActive", productRepository.countByStatus("ACTIVE"),
                "lowStockCount", productRepository.findLowStock(5, org.springframework.data.domain.PageRequest.of(0, 100)).size())));
    }

    @GetMapping("/top")
    @Operation(summary = "Top/best-seller products (internal)")
    public ResponseEntity<ApiResponse<List<ProductSummary>>> getTopProducts(
            @RequestParam(defaultValue = "5") int limit) {
        int size = Math.min(Math.max(limit, 1), 50);
        Pageable pageable = org.springframework.data.domain.PageRequest.of(0, size);
        List<Product> products = productRepository.findBestSellers(pageable);
        if (products.isEmpty()) {
            products = productRepository.search("ACTIVE", null, null, null, null,
                    null, null, null, pageable).getContent();
        }
        return ResponseEntity.ok(ApiResponse.success(products.stream().map(this::toSummary).toList()));
    }

    @GetMapping("/category-distribution")
    @Operation(summary = "Active product counts grouped by categoryId (internal)")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCategoryDistribution() {
        List<Map<String, Object>> data = productRepository.countByCategoryIdGrouped().stream()
                .map(row -> Map.<String, Object>of(
                        "categoryId", row[0],
                        "count", ((Number) row[1]).longValue()))
                .toList();
        return ResponseEntity.ok(ApiResponse.success(data));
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
                .primaryImage(p.getPrimaryImage() != null ? p.getPrimaryImage() : (p.getImages() != null && !p.getImages().isEmpty() ? p.getImages().get(0) : null))
                .status(p.getStatus())
                .rating(p.getRating())
                .reviewCount(p.getReviewCount())
                .build();
    }
}
