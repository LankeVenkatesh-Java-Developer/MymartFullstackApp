package com.mymart.seller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SellerStatusUpdateRequest {

    @NotBlank(message = "Status is required")
    private String status;

    @Size(max = 500)
    private String reason;
}
