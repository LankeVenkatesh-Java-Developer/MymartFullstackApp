package com.mymart.seller.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SellerProfileResponse {

    private Long id;
    private Long userId;
    private String storeName;
    private String description;
    private String contactEmail;
    private String contactMobile;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private String bankAccountName;
    private String bankAccountNumber;
    private String bankIfsc;
    private String upiId;
    private String gstNumber;
    private String documents;
    private String status;
    private String rejectionReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
