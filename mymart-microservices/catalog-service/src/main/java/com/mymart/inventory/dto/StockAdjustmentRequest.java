package com.mymart.inventory.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StockAdjustmentRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    /** Signed delta: positive adds stock, negative removes stock. */
    @NotNull(message = "Quantity delta is required")
    private Integer quantity;

    private String reason;
}
