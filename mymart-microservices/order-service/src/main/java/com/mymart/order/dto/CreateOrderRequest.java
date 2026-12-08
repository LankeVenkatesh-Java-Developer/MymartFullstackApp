package com.mymart.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest {

    @NotEmpty(message = "Order must contain at least one item")
    @Valid
    private List<OrderItemRequest> items;

    @NotNull(message = "Delivery address ID is required")
    private Long addressId;

    @Size(max = 30)
    private String paymentMethod;

    @Size(max = 50)
    private String couponCode;

    private String notes;
}
