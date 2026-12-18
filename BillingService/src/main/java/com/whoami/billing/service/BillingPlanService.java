package com.whoami.billing.service;

import java.util.List;
import java.util.UUID;

import com.whoami.billing.dto.response.BillingPlanResponse;

public interface BillingPlanService {
    java.math.BigDecimal getAmountByPlanType(String planType);
    BillingPlanResponse getByName(String name);
    List<BillingPlanResponse> getByPlanType(String planType);
    List<BillingPlanResponse> getActivePlans();
}