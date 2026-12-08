package com.mymart.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentGatewaySettingsResponse {

    private Long id;
    private String gatewayName;
    private String environment;
    private String keyId;
    private boolean keySecretSet;
    private boolean webhookSecretSet;
    private String currency;
    private boolean enabled;
    private boolean configured;
    private String paymentDescription;
    private boolean enableUpi;
    private boolean enableCards;
    private boolean enableNetbanking;
    private boolean enableWallets;
    private boolean enableCod;
    private BigDecimal minTransactionAmount;
    private BigDecimal maxTransactionAmount;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private List<Map<String, Object>> auditHistory;
}
