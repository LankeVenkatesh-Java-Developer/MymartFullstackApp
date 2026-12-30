package com.mymart.ai.client.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Subset of identity-service SellerProfileResponse used by AI tools.
 * Bank details are intentionally excluded — never expose them to the model.
 */
@Data
public class SellerProfileSummary {
    private Long id;
    private Long userId;
    private String storeName;
    private String description;
    private String contactEmail;
    private String contactMobile;
    private String city;
    private String state;
    private String status;
    private String rejectionReason;
    private LocalDateTime createdAt;
}
