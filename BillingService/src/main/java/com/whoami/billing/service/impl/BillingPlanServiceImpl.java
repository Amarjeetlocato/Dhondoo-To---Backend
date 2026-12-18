package com.whoami.billing.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.whoami.billing.dto.response.BillingPlanResponse;
import com.whoami.billing.repository.BillingPlanRepository;
import com.whoami.billing.service.BillingPlanService;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BillingPlanServiceImpl implements BillingPlanService {

    private final BillingPlanRepository repository;

    @Override
    public BigDecimal getAmountByPlanType(String planType) {
        List<com.whoami.billing.domain.entity.BillingPlan> plans = repository.findByPlanType(planType);
        if (plans.isEmpty()) {
            throw new IllegalArgumentException("No billing plan found for type: " + planType);
        }
        return plans.get(0).getAmount();
    }

    @Override
    public BillingPlanResponse getByName(String name) {
        return repository.findByName(name)
                .map(this::mapToResponse)
                .orElseThrow(() -> new IllegalArgumentException("Billing plan not found with name: " + name));
    }

    @Override
    public List<BillingPlanResponse> getByPlanType(String planType) {
        return repository.findByPlanType(planType)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<BillingPlanResponse> getActivePlans() {
        return repository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private BillingPlanResponse mapToResponse(com.whoami.billing.domain.entity.BillingPlan plan) {
        return BillingPlanResponse.builder()
                .id(plan.getId())
                .name(plan.getName())
                .description(plan.getDescription())
                .amount(plan.getAmount())
                .currency(plan.getCurrency())
                .billingCycle(plan.getBillingCycle())
                .planType(plan.getPlanType())
                .active(plan.isActive())
                .createdAt(plan.getCreatedAt())
                .updatedAt(plan.getUpdatedAt())
                .build();
    }
}
