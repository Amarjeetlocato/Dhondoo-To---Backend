package com.whoami.launch.service.impl;

import org.springframework.stereotype.Service;

import com.whoami.launch.entity.BusinessAccessState;
import com.whoami.launch.enums.BusinessCapability;
import com.whoami.launch.repository.BusinessAccessStateRepository;
import com.whoami.launch.service.BusinessAccessService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class BusinessAccessServiceImpl
        implements BusinessAccessService {

    private static final boolean LIMIT_ENFORCEMENT_ENABLED = false;
    private static final long FREE_PRODUCT_LIMIT = 4;
    private static final long FREE_REEL_LIMIT = 3;
    private static final long FREE_SERVICE_LIMIT = 2;

    private final BusinessAccessStateRepository accessStateRepository;

    @Override
    public void validateCreationAccess(
            String businessId,
            BusinessCapability capability,
            long currentCount) {

        if (businessId == null || businessId.isBlank()) {
            throw new IllegalArgumentException(
                    "Business ID is required"
            );
        }

        if (capability == null) {
            throw new IllegalArgumentException(
                    "Business capability is required"
            );
        }

        if (currentCount < 0) {
            throw new IllegalArgumentException(
                    "Current count cannot be negative"
            );
        }

        // Always fetch or initialize local BusinessAccessState entity
        BusinessAccessState accessState =
                accessStateRepository
                        .findByBusinessId(businessId)
                        .orElseGet(() -> {
                            BusinessAccessState state = new BusinessAccessState();
                            state.setBusinessId(businessId);
                            state.setVerified(false);
                            state.setSubscriptionActive(false);
                            return accessStateRepository.save(state);
                        });

        // If limit enforcement is disabled, allow creation after fetching state
        if (!LIMIT_ENFORCEMENT_ENABLED) {
            return;
        }

        /*
         * UNLIMITED CREATION: Verified + Active Subscription
         */
        if (accessState.isVerified() && accessState.isSubscriptionActive()) {
            return;
        }

        /*
         * FREE TIER CREATION: Allow creation if current count is within free limits
         */
        long freeLimit = getFreeLimit(capability);
        if (currentCount < freeLimit) {
            log.info("Allowed free tier creation for businessId={}, capability={}, currentCount={}, freeLimit={}",
                    businessId, capability, currentCount, freeLimit);
            return;
        }

        /*
         * Block creation if free limit exceeded and lacking verified/active subscription
         */
        String capabilityName = capability.name().toLowerCase();

        if (!accessState.isVerified() && !accessState.isSubscriptionActive()) {
            throw new IllegalStateException(
                    "You have reached the free limit (" + freeLimit + " " + capabilityName + "s). Please verify your business and upgrade your subscription plan to create more."
            );
        } else if (!accessState.isVerified()) {
            throw new IllegalStateException(
                    "You have reached the free limit (" + freeLimit + " " + capabilityName + "s). Please verify your business to create more."
            );
        } else {
            throw new IllegalStateException(
                    "You have reached the free limit (" + freeLimit + " " + capabilityName + "s). Please upgrade your subscription plan to create more."
            );
        }
    }

    private long getFreeLimit(
            BusinessCapability capability) {

        return switch (capability) {

            case PRODUCT ->
                    FREE_PRODUCT_LIMIT;

            case REEL ->
                    FREE_REEL_LIMIT;

            case SERVICE ->
                    FREE_SERVICE_LIMIT;
        };
    }
}
