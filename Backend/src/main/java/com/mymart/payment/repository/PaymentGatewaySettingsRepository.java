package com.mymart.payment.repository;

import com.mymart.payment.entity.PaymentGatewaySettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentGatewaySettingsRepository extends JpaRepository<PaymentGatewaySettings, Long> {

    Optional<PaymentGatewaySettings> findByGatewayName(String gatewayName);
}
