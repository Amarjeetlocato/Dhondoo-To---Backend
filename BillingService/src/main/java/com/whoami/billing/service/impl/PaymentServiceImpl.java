package com.whoami.billing.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.whoami.billing.domain.entity.Payment;
import com.whoami.billing.domain.entity.PaymentGateway;
import com.whoami.billing.domain.entity.PaymentStatus;
import com.whoami.billing.domain.entity.Subscription;
import com.whoami.billing.domain.entity.SubscriptionStatus;
import com.whoami.billing.dto.request.CreatePaymentRequest;
import com.whoami.billing.dto.response.PaymentResponse;
import com.whoami.billing.gateway.PaymentGatewayClient;
import com.whoami.billing.gateway.PaymentGatewayFactory;
import com.whoami.billing.kafka.BillingEventProducer;
import com.whoami.billing.repository.PaymentRepository;
import com.whoami.billing.repository.SubscriptionRepository;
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
    private final SubscriptionRepository subscriptionRepository;
    private final BillingEventProducer billingEventProducer;
    private final BillingPlanService billingPlanService;
    private final SubscriptionService subscriptionService;
    private final PaymentGatewayFactory paymentGatewayFactory;

    @Override
    @Transactional
    public PaymentResponse create(CreatePaymentRequest request) {

        String customerId = request.getCustomerId().trim();
        String planType = request.getPlanType().trim().toUpperCase();

        // 1. Block duplicate verification payment (for VERIFICATION or COMBO)
        if ("VERIFICATION".equals(planType) || "COMBO".equals(planType)) {
            boolean alreadyVerified = !repository.findByCustomerIdAndPlanTypeAndStatusIn(
                    customerId, "VERIFICATION", java.util.List.of(PaymentStatus.SUCCESS)
            ).isEmpty() || !repository.findByCustomerIdAndPlanTypeAndStatusIn(
                    customerId, "COMBO", java.util.List.of(PaymentStatus.SUCCESS)
            ).isEmpty();
            if (alreadyVerified && "VERIFICATION".equals(planType)) {
                throw new IllegalStateException("Customer is already verified.");
            }
            if (alreadyVerified && "COMBO".equals(planType)) {
                throw new IllegalStateException("Customer is already verified. Please choose a subscription plan instead of Combo.");
            }
        }

        // 2. Block duplicate subscription purchase while an active subscription exists
        if ("DAILY".equals(planType) || "MONTHLY".equals(planType) || "COMBO".equals(planType)) {
            java.time.LocalDate today = java.time.LocalDate.now();
            java.util.Optional<Subscription> activeSub = subscriptionRepository
                    .findByCustomerIdAndStatus(customerId, SubscriptionStatus.ACTIVE)
                    .stream()
                    .filter(sub -> sub.getEndDate() == null || !sub.getEndDate().isBefore(today))
                    .findFirst();
            if (activeSub.isPresent()) {
                String validUntil = activeSub.get().getEndDate() != null
                        ? activeSub.get().getEndDate().toString()
                        : "active";
                throw new IllegalStateException("Your subscription is already active until " + validUntil + ".");
            }
        }

        // 3. Reuse an existing CREATED (pending) order to prevent duplicate Razorpay orders
        java.util.List<Payment> pendingPayments = repository.findByCustomerIdAndPlanTypeAndStatusIn(
                customerId,
                planType,
                java.util.List.of(PaymentStatus.CREATED)
        );
        if (!pendingPayments.isEmpty()) {
            Payment existingPending = pendingPayments.get(0);
            log.info("Returning existing pending payment order for customer {} and plan {}", customerId, planType);
            return mapToResponse(existingPending);
        }

        BigDecimal finalAmount = billingPlanService.getAmountByPlanType(planType);

        PaymentGatewayClient gatewayClient = paymentGatewayFactory.getClient(request.getGateway());

        String gatewayOrderId = gatewayClient.createPaymentOrder(
                UUID.randomUUID().toString(),
                finalAmount,
                request.getCurrency()
        );

        Payment payment = Payment.builder()
                .customerId(customerId)
                .planType(planType)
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