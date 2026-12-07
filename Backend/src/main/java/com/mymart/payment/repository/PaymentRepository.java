package com.mymart.payment.repository;

import com.mymart.payment.entity.Payment;
import com.mymart.payment.entity.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPaymentNumber(String paymentNumber);

    List<Payment> findByOrder_IdOrderByCreatedAtDesc(Long orderId);

    List<Payment> findByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<Payment> findFirstByOrder_IdAndStatusOrderByCreatedAtDesc(Long orderId, PaymentStatus status);

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);

    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);

    boolean existsByOrder_IdAndStatus(Long orderId, PaymentStatus status);

    @Query("SELECT p FROM Payment p WHERE "
            + "(:status IS NULL OR p.status = :status) AND "
            + "(:method IS NULL OR p.method = :method) AND "
            + "(:userId IS NULL OR p.user.id = :userId) AND "
            + "(:orderId IS NULL OR p.order.id = :orderId) AND "
            + "(:startDate IS NULL OR p.createdAt >= :startDate) AND "
            + "(:endDate IS NULL OR p.createdAt <= :endDate) AND "
            + "(:search IS NULL OR p.paymentNumber LIKE %:search% OR p.order.orderNumber LIKE %:search% "
            + "OR p.gatewayPaymentId LIKE %:search% OR p.user.firstName LIKE %:search% "
            + "OR p.user.lastName LIKE %:search% OR p.user.email LIKE %:search%)")
    Page<Payment> searchAdmin(@Param("status") PaymentStatus status,
                              @Param("method") String method,
                              @Param("userId") Long userId,
                              @Param("orderId") Long orderId,
                              @Param("startDate") LocalDateTime startDate,
                              @Param("endDate") LocalDateTime endDate,
                              @Param("search") String search,
                              Pageable pageable);

    @Query("SELECT p.status AS status, COUNT(p) AS count, COALESCE(SUM(p.amount),0) AS total "
            + "FROM Payment p GROUP BY p.status")
    List<Object[]> countByStatus();

    @Query("SELECT COALESCE(SUM(p.amount),0) FROM Payment p WHERE p.status = 'SUCCESS'")
    java.math.BigDecimal sumSuccessfulAmount();

    @Query("SELECT COALESCE(SUM(p.refundAmount),0) FROM Payment p")
    java.math.BigDecimal sumRefundedAmount();

    @Query("SELECT COALESCE(p.method,'UNKNOWN'), COALESCE(SUM(p.amount),0) FROM Payment p "
            + "WHERE p.status = 'SUCCESS' GROUP BY p.method")
    List<Object[]> sumSuccessfulByMethod();
}
