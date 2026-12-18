package com.whoami.billing.controller;

import com.whoami.billing.service.BillingPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/billing/plans/price")
@RequiredArgsConstructor
public class BillingPlanController {

    private final BillingPlanService billingPlanService;

    @GetMapping("/verification")
    public ResponseEntity<BigDecimal> getVerificationAmount() {
        return ResponseEntity.ok(billingPlanService.getAmountByPlanType("VERIFICATION"));
    }

    @GetMapping("/daily")
    public ResponseEntity<BigDecimal> getDailySubscriptionAmount() {
        return ResponseEntity.ok(billingPlanService.getAmountByPlanType("DAILY"));
    }

    @GetMapping("/monthly")
    public ResponseEntity<BigDecimal> getMonthlySubscriptionAmount() {
        return ResponseEntity.ok(billingPlanService.getAmountByPlanType("MONTHLY"));
    }

    @GetMapping("/combo")
    public ResponseEntity<BigDecimal> getComboAmount() {
        return ResponseEntity.ok(billingPlanService.getAmountByPlanType("COMBO"));
    }
}
