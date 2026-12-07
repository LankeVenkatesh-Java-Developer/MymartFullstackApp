package com.mymart.payment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.common.exception.BadRequestException;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.payment.dto.PaymentGatewaySettingsRequest;
import com.mymart.payment.dto.PaymentGatewaySettingsResponse;
import com.mymart.payment.dto.PaymentTestResult;
import com.mymart.payment.entity.PaymentGatewaySettings;
import com.mymart.payment.entity.PaymentGatewaySettingsAudit;
import com.mymart.payment.repository.PaymentGatewaySettingsAuditRepository;
import com.mymart.payment.repository.PaymentGatewaySettingsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentGatewaySettingsService {

    private final PaymentGatewaySettingsRepository repository;
    private final PaymentGatewaySettingsAuditRepository auditRepository;
    private final PaymentCryptoService cryptoService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.payment.razorpay-key-id:}")
    private String envKeyId;

    @Value("${app.payment.razorpay-key-secret:}")
    private String envKeySecret;

    @Value("${app.payment.razorpay-webhook-secret:}")
    private String envWebhookSecret;

    /** Effective Razorpay credentials used by the payment gateway at runtime. */
    public record RazorpayConfig(String keyId, String keySecret, String webhookSecret,
                                 boolean enabled, String environment, String currency,
                                 boolean enableUpi, boolean enableCards, boolean enableNetbanking,
                                 boolean enableWallets, boolean enableCod,
                                 BigDecimal minAmount, BigDecimal maxAmount,
                                 String paymentDescription) {
        public boolean isConfigured() {
            return keyId != null && !keyId.isBlank()
                    && keySecret != null && !keySecret.isBlank();
        }
    }

    @Transactional(readOnly = true)
    public PaymentGatewaySettingsResponse getSettings() {
        return repository.findByGatewayName(PaymentGatewaySettings.GATEWAY_RAZORPAY)
                .map(this::toResponse)
                .orElseGet(this::envFallbackResponse);
    }

    @Transactional
    public PaymentGatewaySettingsResponse saveSettings(PaymentGatewaySettingsRequest request) {
        PaymentGatewaySettings settings = repository
                .findByGatewayName(PaymentGatewaySettings.GATEWAY_RAZORPAY)
                .orElseGet(() -> PaymentGatewaySettings.builder()
                        .gatewayName(PaymentGatewaySettings.GATEWAY_RAZORPAY)
                        .build());

        Map<String, String> changes = new LinkedHashMap<>();

        if (!Objects.equals(settings.getEnvironment(), request.getEnvironment())) {
            changes.put("environment", settings.getEnvironment() + " -> " + request.getEnvironment());
            settings.setEnvironment(request.getEnvironment());
        }
        if (request.getKeyId() != null && !request.getKeyId().isBlank()
                && !Objects.equals(settings.getKeyId(), request.getKeyId().trim())) {
            changes.put("keyId", "updated");
            settings.setKeyId(request.getKeyId().trim());
        }
        if (request.getKeySecret() != null && !request.getKeySecret().isBlank()) {
            changes.put("keySecret", "updated");
            settings.setKeySecretEncrypted(cryptoService.encrypt(request.getKeySecret()));
        }
        if (request.getWebhookSecret() != null && !request.getWebhookSecret().isBlank()) {
            changes.put("webhookSecret", "updated");
            settings.setWebhookSecretEncrypted(cryptoService.encrypt(request.getWebhookSecret()));
        }
        if (!Objects.equals(settings.getCurrency(), request.getCurrency())) {
            changes.put("currency", settings.getCurrency() + " -> " + request.getCurrency());
            settings.setCurrency(request.getCurrency());
        }
        if (request.getEnabled() != null && settings.isEnabled() != request.getEnabled()) {
            changes.put("enabled", settings.isEnabled() + " -> " + request.getEnabled());
            settings.setEnabled(request.getEnabled());
        }
        if (request.getPaymentDescription() != null
                && !Objects.equals(settings.getPaymentDescription(), request.getPaymentDescription())) {
            changes.put("paymentDescription", "updated");
            settings.setPaymentDescription(request.getPaymentDescription());
        }
        applyBoolean(changes, "enableUpi", settings.isEnableUpi(), request.getEnableUpi(), settings::setEnableUpi);
        applyBoolean(changes, "enableCards", settings.isEnableCards(), request.getEnableCards(), settings::setEnableCards);
        applyBoolean(changes, "enableNetbanking", settings.isEnableNetbanking(), request.getEnableNetbanking(), settings::setEnableNetbanking);
        applyBoolean(changes, "enableWallets", settings.isEnableWallets(), request.getEnableWallets(), settings::setEnableWallets);
        applyBoolean(changes, "enableCod", settings.isEnableCod(), request.getEnableCod(), settings::setEnableCod);
        if (request.getMinTransactionAmount() != null
                && (settings.getMinTransactionAmount() == null
                    || settings.getMinTransactionAmount().compareTo(request.getMinTransactionAmount()) != 0)) {
            changes.put("minTransactionAmount",
                    settings.getMinTransactionAmount() + " -> " + request.getMinTransactionAmount());
            settings.setMinTransactionAmount(request.getMinTransactionAmount());
        }
        if (request.getMaxTransactionAmount() != null
                && (settings.getMaxTransactionAmount() == null
                    || settings.getMaxTransactionAmount().compareTo(request.getMaxTransactionAmount()) != 0)) {
            changes.put("maxTransactionAmount",
                    settings.getMaxTransactionAmount() + " -> " + request.getMaxTransactionAmount());
            settings.setMaxTransactionAmount(request.getMaxTransactionAmount());
        }

        if (settings.getMinTransactionAmount() != null && settings.getMaxTransactionAmount() != null
                && settings.getMinTransactionAmount().compareTo(settings.getMaxTransactionAmount()) > 0) {
            throw new BadRequestException("Minimum transaction amount cannot exceed maximum transaction amount");
        }

        try {
            settings.setUpdatedBy(SecurityUtils.getCurrentUser().getEmail());
        } catch (Exception ignored) {
            settings.setUpdatedBy("system");
        }

        PaymentGatewaySettings saved = repository.save(settings);
        recordAudit(saved.getGatewayName(), "SAVE", changes);
        log.info("Payment gateway settings saved by {}: {}", saved.getUpdatedBy(), changes);
        return toResponse(saved);
    }

    @Transactional
    public PaymentGatewaySettingsResponse toggle(boolean enabled) {
        PaymentGatewaySettings settings = repository
                .findByGatewayName(PaymentGatewaySettings.GATEWAY_RAZORPAY)
                .orElseThrow(() -> new BadRequestException("Payment gateway is not configured yet"));
        if (settings.isEnabled() == enabled) {
            return toResponse(settings);
        }
        settings.setEnabled(enabled);
        try {
            settings.setUpdatedBy(SecurityUtils.getCurrentUser().getEmail());
        } catch (Exception ignored) {
            settings.setUpdatedBy("system");
        }
        PaymentGatewaySettings saved = repository.save(settings);
        recordAudit(saved.getGatewayName(), enabled ? "ENABLED" : "DISABLED",
                Map.of("enabled", String.valueOf(enabled)));
        return toResponse(saved);
    }

    /**
     * Validates Razorpay credentials by performing an authenticated API call.
     */
    public PaymentTestResult testConnection() {
        RazorpayConfig config = getEffectiveConfig();
        long start = System.currentTimeMillis();
        if (!config.isConfigured()) {
            return PaymentTestResult.builder()
                    .success(false)
                    .message("Razorpay credentials are not configured")
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }
        try {
            RestClient client = RestClient.builder()
                    .baseUrl("https://api.razorpay.com")
                    .defaultHeader("Authorization", "Basic " + Base64.getEncoder()
                            .encodeToString((config.keyId() + ":" + config.keySecret())
                                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                    .build();
            client.get().uri("/v1/payments?count=1").retrieve().toBodilessEntity();
            return PaymentTestResult.builder()
                    .success(true)
                    .message("Razorpay connection successful (" + config.environment() + " mode)")
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        } catch (Exception e) {
            log.warn("Razorpay connection test failed: {}", e.getMessage());
            return PaymentTestResult.builder()
                    .success(false)
                    .message("Connection failed: " + e.getMessage())
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }
    }

    /**
     * Returns the effective Razorpay configuration: DB settings when present,
     * otherwise environment-variable fallback.
     */
    @Transactional(readOnly = true)
    public RazorpayConfig getEffectiveConfig() {
        return repository.findByGatewayName(PaymentGatewaySettings.GATEWAY_RAZORPAY)
                .map(s -> new RazorpayConfig(
                        s.getKeyId(),
                        cryptoService.decrypt(s.getKeySecretEncrypted()),
                        cryptoService.decrypt(s.getWebhookSecretEncrypted()),
                        s.isEnabled(),
                        s.getEnvironment(),
                        s.getCurrency(),
                        s.isEnableUpi(), s.isEnableCards(), s.isEnableNetbanking(),
                        s.isEnableWallets(), s.isEnableCod(),
                        s.getMinTransactionAmount(), s.getMaxTransactionAmount(),
                        s.getPaymentDescription()))
                .orElseGet(() -> new RazorpayConfig(
                        envKeyId, envKeySecret, envWebhookSecret,
                        false, "TEST", "INR",
                        true, true, true, true, false,
                        BigDecimal.ONE, new BigDecimal("1000000.00"), null));
    }

    private void applyBoolean(Map<String, String> changes, String field, boolean current,
                              Boolean requested, java.util.function.Consumer<Boolean> setter) {
        if (requested != null && current != requested) {
            changes.put(field, current + " -> " + requested);
            setter.accept(requested);
        }
    }

    private void recordAudit(String gatewayName, String action, Map<String, String> changes) {
        try {
            auditRepository.save(PaymentGatewaySettingsAudit.builder()
                    .gatewayName(gatewayName)
                    .action(action)
                    .changedBy(currentUserEmail())
                    .changes(changes.isEmpty() ? null : changes.toString())
                    .build());
        } catch (Exception e) {
            log.warn("Failed to record payment gateway audit entry: {}", e.getMessage());
        }
    }

    private String currentUserEmail() {
        try {
            return SecurityUtils.getCurrentUser().getEmail();
        } catch (Exception e) {
            return "system";
        }
    }

    private PaymentGatewaySettingsResponse toResponse(PaymentGatewaySettings s) {
        List<Map<String, Object>> history = auditRepository
                .findByGatewayNameOrderByCreatedAtDesc(s.getGatewayName()).stream()
                .limit(20)
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("action", a.getAction());
                    m.put("changedBy", a.getChangedBy());
                    m.put("changes", a.getChanges());
                    m.put("createdAt", a.getCreatedAt());
                    return m;
                })
                .toList();
        return PaymentGatewaySettingsResponse.builder()
                .id(s.getId())
                .gatewayName(s.getGatewayName())
                .environment(s.getEnvironment())
                .keyId(s.getKeyId())
                .keySecretSet(s.getKeySecretEncrypted() != null && !s.getKeySecretEncrypted().isBlank())
                .webhookSecretSet(s.getWebhookSecretEncrypted() != null && !s.getWebhookSecretEncrypted().isBlank())
                .currency(s.getCurrency())
                .enabled(s.isEnabled())
                .configured(s.getKeyId() != null && !s.getKeyId().isBlank()
                        && s.getKeySecretEncrypted() != null && !s.getKeySecretEncrypted().isBlank())
                .paymentDescription(s.getPaymentDescription())
                .enableUpi(s.isEnableUpi())
                .enableCards(s.isEnableCards())
                .enableNetbanking(s.isEnableNetbanking())
                .enableWallets(s.isEnableWallets())
                .enableCod(s.isEnableCod())
                .minTransactionAmount(s.getMinTransactionAmount())
                .maxTransactionAmount(s.getMaxTransactionAmount())
                .updatedAt(s.getUpdatedAt())
                .updatedBy(s.getUpdatedBy())
                .auditHistory(history)
                .build();
    }

    private PaymentGatewaySettingsResponse envFallbackResponse() {
        RazorpayConfig env = getEffectiveConfig();
        return PaymentGatewaySettingsResponse.builder()
                .gatewayName(PaymentGatewaySettings.GATEWAY_RAZORPAY)
                .environment(env.environment())
                .keyId(env.keyId())
                .keySecretSet(env.keySecret() != null && !env.keySecret().isBlank())
                .webhookSecretSet(env.webhookSecret() != null && !env.webhookSecret().isBlank())
                .currency(env.currency())
                .enabled(false)
                .configured(env.isConfigured())
                .enableUpi(env.enableUpi())
                .enableCards(env.enableCards())
                .enableNetbanking(env.enableNetbanking())
                .enableWallets(env.enableWallets())
                .enableCod(env.enableCod())
                .minTransactionAmount(env.minAmount())
                .maxTransactionAmount(env.maxAmount())
                .build();
    }
}
