package com.mymart.product.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import com.mymart.product.dto.ProductRequest;
import com.mymart.product.dto.ProductResponse;
import com.mymart.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Admin-facing alias for product management. Delegates to {@link ProductService};
 * the canonical public endpoints live under /api/products.
 */
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Products", description = "Administrative product management")
public class AdminProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "List products with filters (admin)")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) Integer minDiscount,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int limit) {
        return ResponseEntity.ok(ApiResponse.success(productService.getAdminProducts(
                search, categoryId, brand, minPrice, maxPrice, inStock, minDiscount,
                status, sort, page, limit)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(productService.getProductById(id)));
    }

    @PostMapping
    @Operation(summary = "Create a product (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created successfully", productService.createProduct(request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> update(
            @PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Product updated successfully",
                productService.updateProduct(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete (deactivate) a product (admin)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted successfully"));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a product (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> updateStatus(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        String status = body != null ? body.get("status") : null;
        return ResponseEntity.ok(ApiResponse.success("Product status updated",
                productService.updateProductStatus(id, status)));
    }

    @PostMapping("/{id}/images")
    @Operation(summary = "Upload a product image (admin)")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean primary) throws Exception {
        String url = productService.uploadImage(id, file, primary);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded successfully", Map.of("url", url)));
    }

    @DeleteMapping("/{id}/images")
    @Operation(summary = "Remove a product image (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> removeImage(
            @PathVariable Long id, @RequestParam("url") String url) {
        return ResponseEntity.ok(ApiResponse.success("Image removed successfully",
                productService.removeImage(id, url)));
    }

    @PutMapping("/{id}/images/primary")
    @Operation(summary = "Set the primary product image (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> setPrimaryImage(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success("Primary image updated",
                productService.setPrimaryImage(id, body != null ? body.get("url") : null)));
    }
}
