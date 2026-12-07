package com.mymart.payment.repository;

import com.mymart.payment.entity.PaymentGatewaySettingsAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentGatewaySettingsAuditRepository extends JpaRepository<PaymentGatewaySettingsAudit, Long> {

    List<PaymentGatewaySettingsAudit> findByGatewayNameOrderByCreatedAtDesc(String gatewayName);
}
