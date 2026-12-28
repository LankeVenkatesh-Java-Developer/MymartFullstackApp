package com.mymart.inventory.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.inventory.client.dto.ProductSummary;
import com.mymart.inventory.internal.ProductStockAdapter;
import com.mymart.inventory.dto.InventoryTransactionRequest;
import com.mymart.inventory.dto.InventoryTransactionResponse;
import com.mymart.inventory.dto.StockAdjustmentRequest;
import com.mymart.inventory.entity.InventoryTransaction;
import com.mymart.inventory.entity.InventoryTransactionType;
import com.mymart.inventory.repository.InventoryTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryService {

    private final InventoryTransactionRepository transactionRepository;
    private final ProductStockAdapter productClient;

    @Transactional
    public List<InventoryTransactionResponse> recordTransactions(List<InventoryTransactionRequest> requests) {
        List<InventoryTransaction> saved = requests.stream()
                .map(this::toEntity)
                .map(transactionRepository::save)
                .toList();
        return saved.stream().map(this::toResponse).toList();
    }

    public PageResponse<InventoryTransactionResponse> search(Long productId, Long orderId,
                                                             String type, String search,
                                                             int page, int limit) {
        InventoryTransactionType typeEnum = null;
        if (type != null && !type.isBlank()) {
            try {
                typeEnum = InventoryTransactionType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException e) {
                typeEnum = null;
            }
        }
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(limit, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<InventoryTransaction> result = transactionRepository.search(
                productId, orderId, typeEnum,
                (search == null || search.isBlank()) ? null : search.trim(),
                pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public List<InventoryTransactionResponse> getByProduct(Long productId) {
        return transactionRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(this::toResponse).toList();
    }

    public List<InventoryTransactionResponse> getByOrder(Long orderId) {
        return transactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(this::toResponse).toList();
    }

    /**
     * Admin stock adjustment: applies a signed delta to product stock via
     * product-service and records an ADJUSTMENT transaction in the ledger.
     */
    @Transactional
    public InventoryTransactionResponse adjustStock(StockAdjustmentRequest request) {
        if (request.getQuantity() == null || request.getQuantity() == 0) {
            throw new BadRequestException("Quantity delta must be non-zero");
        }

        ProductSummary product = getProduct(request.getProductId());
        int delta = request.getQuantity();

        var response = delta > 0
                ? productClient.incrementStock(product.getId(), Map.of("quantity", delta))
                : productClient.decrementStock(product.getId(), Map.of("quantity", -delta));
        if (response == null || !response.isSuccess()) {
            throw new BadRequestException("Stock adjustment failed: product-service unavailable or insufficient stock");
        }

        InventoryTransaction transaction = transactionRepository.save(InventoryTransaction.builder()
                .productId(product.getId())
                .productName(product.getName())
                .sku(product.getSku())
                .type(InventoryTransactionType.ADJUSTMENT)
                .quantity(delta)
                .reference(request.getReason() != null ? request.getReason() : "ADMIN-ADJUSTMENT")
                .createdBy(currentUser())
                .build());
        log.info("Stock adjusted for product {} by {} ({}), new stock: {}",
                product.getId(), delta, request.getReason(), response.getData().get("stockQuantity"));
        return toResponse(transaction);
    }

    public List<ProductSummary> getLowStock(int threshold, Integer limit) {
        var response = productClient.getLowStock(threshold, limit);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return List.of();
        }
        return response.getData();
    }

    private ProductSummary getProduct(Long productId) {
        var response = productClient.getProduct(productId);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ResourceNotFoundException("Product not found");
        }
        return response.getData();
    }

    private InventoryTransaction toEntity(InventoryTransactionRequest r) {
        return InventoryTransaction.builder()
                .productId(r.getProductId())
                .productName(r.getProductName())
                .sku(r.getSku())
                .orderId(r.getOrderId())
                .orderNumber(r.getOrderNumber())
                .type(r.getType())
                .quantity(r.getQuantity())
                .reference(r.getReference())
                .createdBy(r.getCreatedBy() != null ? r.getCreatedBy() : "system")
                .build();
    }

    public InventoryTransactionResponse toResponse(InventoryTransaction t) {
        return InventoryTransactionResponse.builder()
                .id(t.getId())
                .productId(t.getProductId())
                .productName(t.getProductName())
                .sku(t.getSku())
                .orderId(t.getOrderId())
                .orderNumber(t.getOrderNumber())
                .type(t.getType().name())
                .quantity(t.getQuantity())
                .reference(t.getReference())
                .createdBy(t.getCreatedBy())
                .createdAt(t.getCreatedAt())
                .build();
    }

    private String currentUser() {
        try {
            String email = SecurityUtils.getCurrentUserEmail();
            return email != null ? email : "user-" + SecurityUtils.getCurrentUserId();
        } catch (Exception e) {
            return "system";
        }
    }
}
