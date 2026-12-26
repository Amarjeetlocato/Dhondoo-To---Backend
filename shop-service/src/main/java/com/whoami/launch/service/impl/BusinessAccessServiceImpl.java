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

    private static final boolean LIMIT_ENFORCEMENT_ENABLED = true;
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
         * UNLIMITED CREATION: Active Subscription
         */
        if (accessState.isSubscriptionActive()) {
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
         * Block creation if free limit exceeded and subscription is not active
         */
        String capabilityName = capability.name().toUpperCase();
        String errorCode = capabilityName + "_LIMIT_REACHED";
        log.warn("Business creation blocked: businessId={}, capability={}, currentCount={}, freeLimit={}",
                businessId, capability, currentCount, freeLimit);
        throw new com.locato.exception.BusinessLimitExceededException(
                errorCode,
                "You have reached the free limit (" + freeLimit + " " + capability.name().toLowerCase() + "s). Please upgrade your subscription plan to create more.",
                businessId,
                capabilityName,
                freeLimit,
                currentCount
        );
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
