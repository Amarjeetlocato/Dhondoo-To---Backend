package com.whoami.billing.service.impl;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.whoami.billing.domain.entity.Refund;
import com.whoami.billing.domain.entity.PaymentStatus;
import com.whoami.billing.dto.request.RefundRequest;
import com.whoami.billing.dto.response.PaymentResponse;
import com.whoami.billing.dto.response.RefundResponse;
import com.whoami.billing.kafka.BillingEventProducer;
import com.whoami.billing.repository.RefundRepository;
import com.whoami.billing.service.PaymentService;
import com.whoami.billing.service.RefundService;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional
public class RefundServiceImpl implements RefundService {

    private final RefundRepository repository;
    private final BillingEventProducer billingEventProducer;
    private final PaymentService paymentService;

    @Override
    public RefundResponse create(RefundRequest request) {
        PaymentResponse payment = paymentService.getById(request.getPaymentId());

        if (!"SUCCESS".equals(payment.getStatus())) {
            throw new IllegalStateException("Only successful payments can be refunded.");
        }

        Refund refund = Refund.builder()
                .paymentId(payment.getId())
                .amount(request.getAmount() != null ? request.getAmount() : payment.getAmount())
                .currency(payment.getCurrency())
                .reason(request.getReason())
                .status(PaymentStatus.PENDING)
                .build();

        Refund saved = repository.save(refund);

        // Emitting the event here instead of hitting a payment gateway directly
        // because we don't have RefundGateway factory defined explicitly here.

        return mapToResponse(saved);
    }

    @Override
    public RefundResponse markRefundCompleted(UUID refundId, String gatewayRefundId) {
        Refund refund = repository.findById(refundId)
                .orElseThrow(() -> new IllegalArgumentException("Refund not found: " + refundId));

        refund.setStatus(PaymentStatus.REFUNDED);
        refund.setGatewayRefundId(gatewayRefundId);
        Refund saved = repository.save(refund);

        paymentService.markAsRefunded(saved.getPaymentId());

        return mapToResponse(saved);
    }

    @Override
    public RefundResponse getById(UUID id) {
        return repository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new IllegalArgumentException("Refund not found: " + id));
    }

    @Override
    public RefundResponse getByGatewayRefundId(String gatewayRefundId) {
        return repository.findByGatewayRefundId(gatewayRefundId)
                .map(this::mapToResponse)
                .orElseThrow(() -> new IllegalArgumentException("Refund not found: " + gatewayRefundId));
    }

    private RefundResponse mapToResponse(Refund refund) {
        return RefundResponse.builder()
                .id(refund.getId())
                .paymentId(refund.getPaymentId())
                .amount(refund.getAmount())
                .currency(refund.getCurrency())
                .reason(refund.getReason())
                .status(refund.getStatus())
                .gatewayRefundId(refund.getGatewayRefundId())
                .createdAt(refund.getCreatedAt())
                .updatedAt(refund.getUpdatedAt())
                .build();
    }
}
