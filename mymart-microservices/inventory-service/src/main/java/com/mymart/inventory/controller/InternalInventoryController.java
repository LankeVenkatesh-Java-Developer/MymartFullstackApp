package com.mymart.inventory.controller;

import com.mymart.common.response.ApiResponse;
import com.mymart.inventory.dto.InventoryTransactionRequest;
import com.mymart.inventory.dto.InventoryTransactionResponse;
import com.mymart.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Internal service-to-service endpoints (not routed by the API gateway).
 * Used by order-service to record stock reservations/releases.
 */
@RestController
@RequestMapping("/internal/inventory")
@RequiredArgsConstructor
@Tag(name = "Internal Inventory", description = "Service-to-service inventory transaction recording")
public class InternalInventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/transactions")
    @Operation(summary = "Record one or more inventory transactions (internal)")
    public ResponseEntity<ApiResponse<List<InventoryTransactionResponse>>> recordTransactions(
            @Valid @RequestBody List<InventoryTransactionRequest> requests) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.recordTransactions(requests)));
    }

    @GetMapping("/transactions")
    @Operation(summary = "Get transactions by product or order (internal)")
    public ResponseEntity<ApiResponse<List<InventoryTransactionResponse>>> getTransactions(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long orderId) {
        if (productId != null) {
            return ResponseEntity.ok(ApiResponse.success(inventoryService.getByProduct(productId)));
        }
        if (orderId != null) {
            return ResponseEntity.ok(ApiResponse.success(inventoryService.getByOrder(orderId)));
        }
        return ResponseEntity.ok(ApiResponse.success(List.of()));
    }
}
