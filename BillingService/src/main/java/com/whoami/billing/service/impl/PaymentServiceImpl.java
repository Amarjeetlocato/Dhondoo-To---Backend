package com.whoami.billing.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.whoami.billing.domain.entity.Payment;
import com.whoami.billing.domain.entity.PaymentGateway;
import com.whoami.billing.domain.entity.PaymentStatus;
import com.whoami.billing.dto.request.CreatePaymentRequest;
import com.whoami.billing.dto.response.PaymentResponse;
import com.whoami.billing.gateway.PaymentGatewayClient;
import com.whoami.billing.gateway.PaymentGatewayFactory;
import com.whoami.billing.kafka.BillingEventProducer;
import com.whoami.billing.repository.PaymentRepository;
import com.whoami.billing.service.BillingPlanService;
import com.whoami.billing.service.PaymentService;
import com.whoami.billing.service.SubscriptionService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository repository;
    private final BillingEventProducer billingEventProducer;
    private final BillingPlanService billingPlanService;
    private final SubscriptionService subscriptionService;
    private final PaymentGatewayFactory paymentGatewayFactory;

    @Override
    @Transactional
    public PaymentResponse create(CreatePaymentRequest request) {

        // Idempotency / Double-Pay Check
        // Check if there is already a PENDING or SUCCESS payment for this exact customer & planType.
        // We do this BEFORE hitting Razorpay to prevent creating duplicate orders.
        java.util.List<Payment> activePayments = repository.findByCustomerIdAndPlanTypeAndStatusIn(
                request.getCustomerId(),
                request.getPlanType(),
                java.util.List.of(PaymentStatus.CREATED, PaymentStatus.SUCCESS)
        );

        if (!activePayments.isEmpty()) {
            Payment existing = activePayments.get(0);
            if (existing.getStatus() == PaymentStatus.SUCCESS) {
                // If they already paid, don't let them pay again (especially useful for VERIFICATION)
                if ("VERIFICATION".equalsIgnoreCase(request.getPlanType())) {
                     throw new IllegalStateException("Customer is already verified.");
                }
                // For subscriptions, if they just paid, we might want to let them pay *again* to extend, 
                // but usually, a frontend should just block it. If they have a PENDING order, return it.
            }
            
            if (existing.getStatus() == PaymentStatus.CREATED) {
                log.info("Returning existing pending payment order for customer {} and plan {}", request.getCustomerId(), request.getPlanType());
                return mapToResponse(existing);
            }
        }

        BigDecimal finalAmount = billingPlanService.getAmountByPlanType(request.getPlanType());
        
        PaymentGatewayClient gatewayClient = paymentGatewayFactory.getClient(request.getGateway());

        String gatewayOrderId = gatewayClient.createPaymentOrder(
                UUID.randomUUID().toString(),
                finalAmount,
                request.getCurrency()
        );

        Payment payment = Payment.builder()
                .customerId(request.getCustomerId())
                .planType(request.getPlanType())
                .gateway(request.getGateway())
                .gatewayOrderId(gatewayOrderId)
                .amount(finalAmount)
                .currency(request.getCurrency())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.CREATED)
                .build();

        Payment saved = repository.save(payment);

        log.info(
                "Payment created: paymentId={}, customerId={}, gateway={}, gatewayOrderId={}",
                saved.getId(),
                saved.getCustomerId(),
                saved.getGateway(),
                saved.getGatewayOrderId()
        );

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse markPaymentSuccess(
            UUID paymentId,
            String gatewayPaymentId,
            String gatewaySignature) {

        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.info("Payment {} is already marked SUCCESS; returning idempotently.", paymentId);
            return mapToResponse(payment);
        }

        String gatewayOrderId = payment.getGatewayOrderId();
        boolean isMockOrder = gatewayOrderId != null && gatewayOrderId.startsWith("order_rzp_mock_");
        if (!isMockOrder) {
            PaymentGatewayClient gatewayClient = paymentGatewayFactory.getClient(payment.getGateway());
            boolean verified = gatewayClient.verifyPayment(
                    gatewayOrderId,
                    gatewayPaymentId,
                    gatewaySignature
            );
            if (!verified) {
                throw new IllegalStateException("Invalid payment signature verification.");
            }
        } else {
            log.warn("Skipping signature verification for mock order: paymentId={}, orderId={}", paymentId, gatewayOrderId);
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setGatewayPaymentId(gatewayPaymentId);
        payment.setGatewaySignature(gatewaySignature);
        payment.setPaidAt(LocalDateTime.now());

        Payment saved = repository.save(payment);

        String planType = saved.getPlanType().toUpperCase();
        String customerId = saved.getCustomerId();

        switch (planType) {
            case "VERIFICATION":
                billingEventProducer.publishVerificationApproved(customerId, saved.getId().toString());
                log.info("Verification payment successful. Published VerificationApprovedEvent for businessId={}", customerId);
                break;

            case "DAILY":
            case "MONTHLY":
                subscriptionService.activateOrExtend(customerId, planType, saved.getGateway());
                billingEventProducer.publishCapabilityEnabled(customerId, "SUBSCRIPTION", saved.getId().toString());
                log.info("{} subscription payment successful. Activated subscription and published CapabilityEnabledEvent for businessId={}", planType, customerId);
                break;

            case "COMBO":
                billingEventProducer.publishVerificationApproved(customerId, saved.getId().toString());
                subscriptionService.activateOrExtend(customerId, "MONTHLY", saved.getGateway());
                billingEventProducer.publishCapabilityEnabled(customerId, "SUBSCRIPTION", saved.getId().toString());
                log.info("Combo payment successful. Verified and subscribed businessId={}", customerId);
                break;

            default:
                log.warn("Unknown plan type paid: {}. Defaulting to subscription.", planType);
                subscriptionService.activateOrExtend(customerId, planType, saved.getGateway());
                billingEventProducer.publishCapabilityEnabled(customerId, "SUBSCRIPTION", saved.getId().toString());
                break;
        }

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse markPaymentFailed(UUID paymentId, String reason) {
        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason(reason);

        Payment saved = repository.save(payment);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse markAsRefunded(UUID paymentId) {
        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));
        payment.setStatus(PaymentStatus.REFUNDED);
        Payment saved = repository.save(payment);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse markAsPartiallyRefunded(UUID paymentId) {
        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));
        payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
        Payment saved = repository.save(payment);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse retryPayment(UUID paymentId) {
        throw new UnsupportedOperationException("Retry functionality needs redesign.");
    }

    @Override
    @Transactional
    public PaymentResponse refundPayment(UUID paymentId, String reason) {
        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Only successful payments can be refunded.");
        }

        PaymentGatewayClient gatewayClient = paymentGatewayFactory.getClient(payment.getGateway());
        gatewayClient.refundPayment(payment.getGatewayPaymentId(), payment.getAmount());

        payment.setStatus(PaymentStatus.REFUNDED);
        Payment saved = repository.save(payment);
        return mapToResponse(saved);
    }

    @Override
    public PaymentResponse getById(UUID id) {
        return repository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + id));
    }

    @Override
    public PaymentResponse getByGatewayOrderId(String gatewayOrderId) {
        return repository.findByGatewayOrderId(gatewayOrderId)
                .map(this::mapToResponse)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found with gatewayOrderId: " + gatewayOrderId));
    }

    @Override
    public PaymentResponse getByGatewayPaymentId(String gatewayPaymentId) {
        return repository.findByGatewayPaymentId(gatewayPaymentId)
                .map(this::mapToResponse)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found with gatewayPaymentId: " + gatewayPaymentId));
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .transactionId(payment.getId()) // Fake transactionId if clients still expect it
                .gateway(payment.getGateway())
                .gatewayOrderId(payment.getGatewayOrderId())
                .gatewayPaymentId(payment.getGatewayPaymentId())
                .gatewaySignature(payment.getGatewaySignature())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .paymentMethod(payment.getPaymentMethod())
                .failureReason(payment.getFailureReason())
                .paidAt(payment.getPaidAt())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}