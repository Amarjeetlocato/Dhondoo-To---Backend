package com.whoami.billing.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.whoami.billing.domain.entity.Payment;
import com.whoami.billing.domain.entity.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);
    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);
    
    // Custom query to find existing pending or success payments for idempotency
    List<Payment> findByCustomerIdAndPlanTypeAndStatusIn(String customerId, String planType, List<PaymentStatus> statuses);
}
