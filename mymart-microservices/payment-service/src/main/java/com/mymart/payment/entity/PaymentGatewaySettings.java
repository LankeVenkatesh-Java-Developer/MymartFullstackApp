package com.mymart.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_gateway_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentGatewaySettings {

    public static final String GATEWAY_RAZORPAY = "RAZORPAY";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "gateway_name", nullable = false, unique = true, length = 30)
    private String gatewayName;

    @Column(nullable = false, length = 10)
    private String environment;

    @Column(name = "key_id", length = 120)
    private String keyId;

    @Column(name = "key_secret_encrypted", columnDefinition = "TEXT")
    private String keySecretEncrypted;

    @Column(name = "webhook_secret_encrypted", columnDefinition = "TEXT")
    private String webhookSecretEncrypted;

    @Column(nullable = false, length = 10)
    private String currency;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "payment_description", length = 255)
    private String paymentDescription;

    @Column(name = "enable_upi", nullable = false)
    private boolean enableUpi;

    @Column(name = "enable_cards", nullable = false)
    private boolean enableCards;

    @Column(name = "enable_netbanking", nullable = false)
    private boolean enableNetbanking;

    @Column(name = "enable_wallets", nullable = false)
    private boolean enableWallets;

    @Column(name = "enable_cod", nullable = false)
    private boolean enableCod;

    @Column(name = "min_transaction_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal minTransactionAmount;

    @Column(name = "max_transaction_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal maxTransactionAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by", length = 255)
    private String updatedBy;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.gatewayName == null) this.gatewayName = GATEWAY_RAZORPAY;
        if (this.environment == null) this.environment = "TEST";
        if (this.currency == null) this.currency = "INR";
        if (this.minTransactionAmount == null) this.minTransactionAmount = BigDecimal.ONE;
        if (this.maxTransactionAmount == null) this.maxTransactionAmount = new BigDecimal("1000000.00");
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
