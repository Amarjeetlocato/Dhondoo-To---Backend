package com.whoami.billing.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.whoami.billing.domain.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findByTransactionId(UUID transactionId);

    Optional<Payment> findFirstByTransactionId(UUID transactionId);

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);
    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);
    
    // Custom query to find existing pending or success payments for idempotency
    java.util.List<Payment> findByCustomerIdAndPlanTypeAndStatusIn(String customerId, String planType, java.util.List<com.whoami.billing.domain.entity.PaymentStatus> statuses);
}