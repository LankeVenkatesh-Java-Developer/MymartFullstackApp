package com.mymart.seller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Public seller registration payload. Creates a user-service account with
 * role SELLER plus a PENDING seller profile in one call.
 */
@Data
public class SellerRegisterRequest {

    // --- Account (user-service) ---
    @NotBlank(message = "First name is required")
    @Size(max = 50)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50)
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email")
    private String email;

    @NotBlank(message = "Mobile is required")
    @Size(min = 10, max = 15)
    private String mobile;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100)
    private String password;

    // --- Store profile ---
    @NotBlank(message = "Store name is required")
    @Size(max = 150)
    private String storeName;

    @Size(max = 1000)
    private String description;

    @Email(message = "Invalid contact email")
    private String contactEmail;

    @Size(max = 15)
    private String contactMobile;

    @Size(max = 255)
    private String addressLine1;

    @Size(max = 255)
    private String addressLine2;

    @Size(max = 80)
    private String city;

    @Size(max = 80)
    private String state;

    @Size(max = 12)
    private String pincode;

    // --- Payout details (optional at registration) ---
    @Size(max = 150)
    private String bankAccountName;

    @Size(max = 30)
    private String bankAccountNumber;

    @Size(max = 15)
    private String bankIfsc;

    @Size(max = 100)
    private String upiId;

    @Size(max = 20)
    private String gstNumber;

    /** JSON array of document URLs */
    private String documents;
}
