package com.mymart.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryTransactionResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String sku;
    private Long orderId;
    private String orderNumber;
    private String type;
    private int quantity;
    private String reference;
    private String createdBy;
    private LocalDateTime createdAt;
}
