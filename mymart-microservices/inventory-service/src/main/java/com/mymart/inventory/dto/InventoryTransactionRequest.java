package com.mymart.inventory.dto;

import com.mymart.inventory.entity.InventoryTransactionType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InventoryTransactionRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    private String productName;

    private String sku;

    private Long orderId;

    private String orderNumber;

    @NotNull(message = "Transaction type is required")
    private InventoryTransactionType type;

    @NotNull(message = "Quantity is required")
    private Integer quantity;

    private String reference;

    private String createdBy;
}
