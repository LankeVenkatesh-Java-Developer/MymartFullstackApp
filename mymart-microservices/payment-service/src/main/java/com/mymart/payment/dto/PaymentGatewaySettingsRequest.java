package com.mymart.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentGatewaySettingsRequest {

    @NotBlank(message = "Environment is required")
    @Pattern(regexp = "TEST|LIVE", message = "Environment must be TEST or LIVE")
    private String environment;

    private String keyId;

    /** Write-only. Blank keeps the existing stored secret. */
    private String keySecret;

    /** Write-only. Blank keeps the existing stored webhook secret. */
    private String webhookSecret;

    @NotBlank(message = "Currency is required")
    @Pattern(regexp = "[A-Z]{3}", message = "Currency must be a 3-letter ISO code")
    private String currency;

    private Boolean enabled;

    private String paymentDescription;

    private Boolean enableUpi;
    private Boolean enableCards;
    private Boolean enableNetbanking;
    private Boolean enableWallets;
    private Boolean enableCod;

    @DecimalMin(value = "0.01", message = "Minimum transaction amount must be positive")
    private BigDecimal minTransactionAmount;

    @DecimalMin(value = "0.01", message = "Maximum transaction amount must be positive")
    private BigDecimal maxTransactionAmount;
}
