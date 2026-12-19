package com.whoami.billing.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.whoami.billing.domain.entity.PaymentGateway;
import com.whoami.billing.domain.entity.Subscription;
import com.whoami.billing.domain.entity.SubscriptionStatus;
import com.whoami.billing.dto.response.SubscriptionResponse;
import com.whoami.billing.repository.SubscriptionRepository;
import com.whoami.billing.service.SubscriptionService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository repository;

    @Override
    public SubscriptionResponse activateOrExtend(String customerId, String planType) {
        return activateOrExtend(customerId, planType, PaymentGateway.RAZORPAY);
    }

    @Override
    public SubscriptionResponse activateOrExtend(String customerId, String planType, PaymentGateway gateway) {
        if (!"DAILY".equalsIgnoreCase(planType) && !"MONTHLY".equalsIgnoreCase(planType) && !"COMBO".equalsIgnoreCase(planType)) {
            throw new IllegalArgumentException("Unknown subscription plan type: " + planType);
        }

        PaymentGateway resolvedGateway = gateway != null ? gateway : PaymentGateway.RAZORPAY;
        Optional<Subscription> existingSub = repository.findByCustomerIdAndStatus(customerId, SubscriptionStatus.ACTIVE).stream().findFirst();

        Subscription subscription;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime newEndTime;

        if (existingSub.isPresent()) {
            subscription = existingSub.get();
            if (subscription.getGateway() == null) {
                subscription.setGateway(resolvedGateway);
            }
            if (subscription.getEndDate() != null && subscription.getEndDate().isAfter(now)) {
                newEndTime = calculateEndTime(subscription.getEndDate(), planType);
            } else {
                newEndTime = calculateEndTime(now, planType);
            }
        } else {
            subscription = Subscription.builder()
                    .customerId(customerId)
                    .planId(UUID.randomUUID()) // fake plan ID since we deleted BillingPlan linking
                    .gateway(resolvedGateway)
                    .status(SubscriptionStatus.ACTIVE)
                    .startDate(now)
                    .build();
            newEndTime = calculateEndTime(now, planType);
        }

        subscription.setEndDate(newEndTime);
        subscription.setNextBillingDate(newEndTime);

        Subscription saved = repository.save(subscription);
        log.info("Subscription activated/extended for customer: {}, gateway: {}, new end time: {}", customerId, resolvedGateway, newEndTime);

        return mapToResponse(saved);
    }

    private LocalDateTime calculateEndTime(LocalDateTime baseDate, String planType) {
        if ("DAILY".equalsIgnoreCase(planType)) {
            return baseDate.plusDays(1);
        } else {
            return baseDate.plusDays(30);
        }
    }

    @Override
    public SubscriptionResponse getById(UUID id) {
        return repository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + id));
    }

    @Override
    public List<SubscriptionResponse> getByCustomerId(String customerId) {
        return repository.findByCustomerId(customerId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public SubscriptionResponse pause(UUID subscriptionId) {
        Subscription subscription = repository.findById(subscriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + subscriptionId));
        subscription.setStatus(SubscriptionStatus.PAUSED);
        return mapToResponse(repository.save(subscription));
    }

    @Override
    public SubscriptionResponse cancel(UUID subscriptionId) {
        Subscription subscription = repository.findById(subscriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + subscriptionId));
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        return mapToResponse(repository.save(subscription));
    }

    @Override
    public SubscriptionResponse expire(UUID subscriptionId) {
        Subscription subscription = repository.findById(subscriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + subscriptionId));
        subscription.setStatus(SubscriptionStatus.EXPIRED);
        return mapToResponse(repository.save(subscription));
    }

    private SubscriptionResponse mapToResponse(Subscription subscription) {
        Long remainingSeconds = null;
        if (subscription.getEndDate() != null && subscription.getStatus() == SubscriptionStatus.ACTIVE) {
            long diff = java.time.Duration.between(LocalDateTime.now(), subscription.getEndDate()).getSeconds();
            remainingSeconds = Math.max(0L, diff);
        }

        return SubscriptionResponse.builder()
                .id(subscription.getId())
                .customerId(subscription.getCustomerId())
                .planId(subscription.getPlanId())
                .gateway(subscription.getGateway())
                .gatewaySubscriptionId(subscription.getGatewaySubscriptionId())
                .status(subscription.getStatus())
                .startDate(subscription.getStartDate())
                .endDate(subscription.getEndDate())
                .nextBillingDate(subscription.getNextBillingDate())
                .remainingSeconds(remainingSeconds)
                .createdAt(subscription.getCreatedAt())
                .updatedAt(subscription.getUpdatedAt())
                .build();
    }
}