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
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog, search, filters and admin product management")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "List products with filters, sorting and pagination")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long category,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) Integer minDiscount,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int limit) {
        Long catId = categoryId != null ? categoryId : category;
        return ResponseEntity.ok(ApiResponse.success(
                productService.getProducts(search, catId, brand, minPrice, maxPrice,
                        inStock, minDiscount, sort, page, limit, false)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by keyword")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                productService.getProducts(q, null, null, null, null, null, null, "relevance", page, limit, false)));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Get product by slug")
    public ResponseEntity<ApiResponse<ProductResponse>> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success(productService.getProductBySlug(slug)));
    }

    @GetMapping("/category/{id}")
    @Operation(summary = "Get products by category")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getByCategory(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int limit) {
        List<ProductResponse> products = productService.getByCategory(id, page, limit);
        return ResponseEntity.ok(ApiResponse.success(Map.of("products", products)));
    }

    @GetMapping("/featured")
    @Operation(summary = "Get featured products")
    public ResponseEntity<ApiResponse<Map<String, List<ProductResponse>>>> getFeatured() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("products", productService.getFeatured())));
    }

    @GetMapping("/trending")
    @Operation(summary = "Get trending products")
    public ResponseEntity<ApiResponse<Map<String, List<ProductResponse>>>> getTrending() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("products", productService.getTrending())));
    }

    @GetMapping("/best-sellers")
    @Operation(summary = "Get best selling products")
    public ResponseEntity<ApiResponse<Map<String, List<ProductResponse>>>> getBestSellers() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("products", productService.getBestSellers())));
    }

    @GetMapping("/latest")
    @Operation(summary = "Get latest products")
    public ResponseEntity<ApiResponse<Map<String, List<ProductResponse>>>> getLatest() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("products", productService.getLatest())));
    }

    @GetMapping("/offers")
    @Operation(summary = "Get products with active offers/discounts")
    public ResponseEntity<ApiResponse<Map<String, List<ProductResponse>>>> getOffers() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("products", productService.getOffers())));
    }

    @GetMapping("/brands")
    @Operation(summary = "Get distinct product brands")
    public ResponseEntity<ApiResponse<List<String>>> getBrands() {
        return ResponseEntity.ok(ApiResponse.success(productService.getBrands()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get active product by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(productService.getActiveProductById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a product (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created successfully", productService.createProduct(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a product (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> update(
            @PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Product updated successfully",
                productService.updateProduct(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete (deactivate) a product (admin)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted successfully"));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate or deactivate a product (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> updateStatus(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        String status = body != null ? body.get("status") : null;
        return ResponseEntity.ok(ApiResponse.success("Product status updated",
                productService.updateProductStatus(id, status)));
    }

    @PostMapping("/{id}/images")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Upload a product image (admin)")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean primary) throws Exception {
        String url = productService.uploadImage(id, file, primary);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded successfully", Map.of("url", url)));
    }

    @DeleteMapping("/{id}/images")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove a product image (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> removeImage(
            @PathVariable Long id, @RequestParam("url") String url) {
        return ResponseEntity.ok(ApiResponse.success("Image removed successfully",
                productService.removeImage(id, url)));
    }

    @PutMapping("/{id}/images/primary")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Set the primary product image (admin)")
    public ResponseEntity<ApiResponse<ProductResponse>> setPrimaryImage(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success("Primary image updated",
                productService.setPrimaryImage(id, body != null ? body.get("url") : null)));
    }
}
