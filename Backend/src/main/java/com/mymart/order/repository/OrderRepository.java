package com.mymart.order.repository;

import com.mymart.order.entity.Order;
import com.mymart.order.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    Page<Order> findByUser_IdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Order> findByUser_IdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status, Pageable pageable);

    @Query("SELECT o FROM Order o WHERE "
            + "(:status IS NULL OR o.status = :status) "
            + "AND (:userId IS NULL OR o.user.id = :userId) "
            + "AND (:search IS NULL OR LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(o.fullName) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(o.user.email) LIKE LOWER(CONCAT('%', :search, '%'))) "
            + "AND (:startDate IS NULL OR o.createdAt >= :startDate) "
            + "AND (:endDate IS NULL OR o.createdAt <= :endDate) "
            + "ORDER BY o.createdAt DESC")
    Page<Order> searchAdmin(@Param("status") OrderStatus status,
                            @Param("userId") Long userId,
                            @Param("search") String search,
                            @Param("startDate") LocalDateTime startDate,
                            @Param("endDate") LocalDateTime endDate,
                            Pageable pageable);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    long countByStatus(@Param("status") OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.total), 0) FROM Order o WHERE o.paymentStatus = 'PAID' "
            + "AND o.status <> 'CANCELLED' AND o.status <> 'REFUNDED'")
    java.math.BigDecimal sumPaidRevenue();

    @Query("SELECT COALESCE(SUM(o.total), 0) FROM Order o WHERE o.paymentStatus = 'PAID' "
            + "AND o.status <> 'CANCELLED' AND o.status <> 'REFUNDED' "
            + "AND o.createdAt >= :start AND o.createdAt < :end")
    java.math.BigDecimal sumRevenueBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.createdAt >= :start AND o.createdAt < :end")
    long countOrdersBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
