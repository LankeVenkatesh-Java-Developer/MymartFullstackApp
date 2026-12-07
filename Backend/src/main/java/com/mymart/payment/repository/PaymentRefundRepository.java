package com.mymart.payment.repository;

import com.mymart.payment.entity.PaymentRefund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRefundRepository extends JpaRepository<PaymentRefund, Long> {

    List<PaymentRefund> findByPayment_IdOrderByCreatedAtDesc(Long paymentId);

    Optional<PaymentRefund> findByRazorpayRefundId(String razorpayRefundId);
}
