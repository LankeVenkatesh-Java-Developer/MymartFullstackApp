package com.mymart.cart.dto;

import com.mymart.product.dto.ProductResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemResponse {

    private Long id;
    private Long productId;
    private ProductResponse product;
    private int quantity;
    private BigDecimal price;
    private BigDecimal total;
}
