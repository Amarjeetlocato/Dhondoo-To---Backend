package com.whoami.launch.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.whoami.launch.dto.BusinessResponseDTO;
import com.whoami.launch.dto.CustomerProfileResponseDTO;
import com.whoami.launch.dto.PageResponse;
import com.whoami.launch.entity.Business;
import com.whoami.launch.entity.BusinessAccessState;
import com.whoami.launch.repository.BusinessAccessStateRepository;
import com.whoami.launch.service.BusinessService;
import com.whoami.launch.service.CustomerProfileService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/businesses")
@Slf4j
public class BusinessControllerInternal {

    private final BusinessService businessService;
    private final CustomerProfileService customerProfileService;
    private final BusinessAccessStateRepository accessStateRepository;

    @GetMapping
    public ResponseEntity<PageResponse<BusinessResponseDTO>> getAllBusinesses(
            Pageable pageable) {

        return ResponseEntity.ok(
                businessService.getAllBusinesses(pageable));
    }

    @GetMapping("/customers")
    public ResponseEntity<PageResponse<CustomerProfileResponseDTO>>
    getAllCustomers(Pageable pageable) {

        return ResponseEntity.ok(
                customerProfileService.getAllcustomers(pageable));
    }

    @GetMapping("/{businessId}")
    public ResponseEntity<Business> getBusiness(
            @PathVariable String businessId) {

        return businessService.getBusinessById(businessId)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    @GetMapping("/{businessId}/access-state")
    public ResponseEntity<BusinessAccessState> getBusinessAccessState(
            @PathVariable String businessId) {

        BusinessAccessState state = accessStateRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    BusinessAccessState s = new BusinessAccessState();
                    s.setBusinessId(businessId);
                    s.setVerified(false);
                    s.setSubscriptionActive(false);
                    s.setPaymentCompleted(false);
                    return accessStateRepository.save(s);
                });

        return ResponseEntity.ok(state);
    }

    @PutMapping("/{businessId}/payment-status")
    public ResponseEntity<BusinessAccessState> updatePaymentStatus(
            @PathVariable String businessId,
            @RequestParam boolean paymentCompleted) {

        BusinessAccessState state = accessStateRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    BusinessAccessState s = new BusinessAccessState();
                    s.setBusinessId(businessId);
                    return s;
                });

        state.setPaymentCompleted(paymentCompleted);
        BusinessAccessState saved = accessStateRepository.save(state);
        log.info("Updated payment status via REST for businessId={}, paymentCompleted={}", businessId, paymentCompleted);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{businessId}/verification-status")
    public ResponseEntity<BusinessAccessState> updateVerificationStatus(
            @PathVariable String businessId,
            @RequestParam boolean verified) {

        BusinessAccessState state = accessStateRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    BusinessAccessState s = new BusinessAccessState();
                    s.setBusinessId(businessId);
                    return s;
                });

        state.setVerified(verified);
        BusinessAccessState saved = accessStateRepository.save(state);
        log.info("Updated verification status via REST for businessId={}, verified={}", businessId, verified);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{businessId}/subscription-status")
    public ResponseEntity<BusinessAccessState> updateSubscriptionStatus(
            @PathVariable String businessId,
            @RequestParam boolean active) {

        BusinessAccessState state = accessStateRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    BusinessAccessState s = new BusinessAccessState();
                    s.setBusinessId(businessId);
                    return s;
                });

        state.setSubscriptionActive(active);
        BusinessAccessState saved = accessStateRepository.save(state);
        log.info("Updated subscription status via REST for businessId={}, active={}", businessId, active);
        return ResponseEntity.ok(saved);
    }
}
