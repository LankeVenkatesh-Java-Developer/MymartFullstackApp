package com.mymart.payment.service;

import com.mymart.common.response.PageResponse;
import com.mymart.payment.dto.PaymentResponse;
import com.mymart.payment.dto.PaymentStatisticsResponse;
import com.mymart.payment.dto.RefundRequest;
import com.mymart.payment.entity.Payment;
import com.mymart.payment.entity.PaymentStatus;
import com.mymart.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminPaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    public PageResponse<PaymentResponse> getPayments(String status, String method, Long customerId,
                                                     Long orderId, String search,
                                                     LocalDateTime startDate, LocalDateTime endDate,
                                                     int page, int limit) {
        PaymentStatus statusEnum = null;
        if (status != null && !status.isBlank()) {
            try {
                statusEnum = PaymentStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                statusEnum = null;
            }
        }
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(limit, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Payment> result = paymentRepository.searchAdmin(
                statusEnum,
                (method == null || method.isBlank()) ? null : method,
                customerId, orderId, startDate, endDate,
                (search == null || search.isBlank()) ? null : search.trim(),
                pageable);
        return PageResponse.of(result, paymentService::toResponse);
    }

    public PaymentResponse getPayment(Long id) {
        return paymentService.getPayment(id);
    }

    public PaymentStatisticsResponse getStatistics() {
        Map<String, Long> byStatus = new HashMap<>();
        long total = 0;
        for (Object[] row : paymentRepository.countByStatus()) {
            String status = String.valueOf(row[0]);
            long count = ((Number) row[1]).longValue();
            byStatus.put(status, count);
            total += count;
        }

        Map<String, BigDecimal> revenueByMethod = new HashMap<>();
        for (Object[] row : paymentRepository.sumSuccessfulByMethod()) {
            revenueByMethod.put(String.valueOf(row[0]), (BigDecimal) row[1]);
        }

        return PaymentStatisticsResponse.builder()
                .totalTransactions(total)
                .successfulPayments(byStatus.getOrDefault("SUCCESS", 0L))
                .failedPayments(byStatus.getOrDefault("FAILED", 0L))
                .pendingPayments(byStatus.getOrDefault("PENDING", 0L))
                .totalRevenue(paymentRepository.sumSuccessfulAmount())
                .totalRefunds(paymentRepository.sumRefundedAmount())
                .paymentsByStatus(byStatus)
                .revenueByMethod(revenueByMethod)
                .build();
    }

    @Transactional
    public PaymentResponse refund(Long paymentId, RefundRequest request) {
        request.setPaymentId(paymentId);
        return paymentService.refund(request);
    }
}
