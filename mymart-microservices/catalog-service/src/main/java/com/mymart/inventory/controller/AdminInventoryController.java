package com.mymart.inventory.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.common.response.PageResponse;
import com.mymart.inventory.client.dto.ProductSummary;
import com.mymart.inventory.dto.InventoryTransactionResponse;
import com.mymart.inventory.dto.StockAdjustmentRequest;
import com.mymart.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/inventory")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Inventory", description = "Inventory transaction ledger, stock adjustments and low-stock reports (admin only)")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/transactions")
    @Operation(summary = "Search inventory transactions with filters")
    public ResponseEntity<ApiResponse<PageResponse<InventoryTransactionResponse>>> getTransactions(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.search(
                productId, orderId, type, search, page, limit)));
    }

    @GetMapping("/transactions/product/{productId}")
    @Operation(summary = "Get transaction history for a product")
    public ResponseEntity<ApiResponse<List<InventoryTransactionResponse>>> getByProduct(
            @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getByProduct(productId)));
    }

    @GetMapping("/transactions/order/{orderId}")
    @Operation(summary = "Get transaction history for an order")
    public ResponseEntity<ApiResponse<List<InventoryTransactionResponse>>> getByOrder(
            @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getByOrder(orderId)));
    }

    @PostMapping("/adjust")
    @Operation(summary = "Adjust product stock (positive adds, negative removes) and record transaction")
    public ResponseEntity<ApiResponse<InventoryTransactionResponse>> adjustStock(
            @Valid @RequestBody StockAdjustmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Stock adjusted",
                inventoryService.adjustStock(request)));
    }

    @GetMapping("/low-stock")
    @Operation(summary = "List products at or below the stock threshold")
    public ResponseEntity<ApiResponse<List<ProductSummary>>> getLowStock(
            @RequestParam(defaultValue = "5") int threshold,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getLowStock(threshold, limit)));
    }
}
