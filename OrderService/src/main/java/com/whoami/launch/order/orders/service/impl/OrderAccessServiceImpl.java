package com.whoami.launch.order.orders.service.impl;

import com.locato.exception.BusinessLimitExceededException;
import com.whoami.launch.order.enums.OrderCapability;
import com.whoami.launch.order.orders.entity.OrderAccessState;
import com.whoami.launch.order.orders.repository.OrderAccessStateRepository;
import com.whoami.launch.order.orders.service.OrderAccessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderAccessServiceImpl implements OrderAccessService {

    private static final boolean LIMIT_ENFORCEMENT_ENABLED = true;
    private static final int FREE_ORDER_LIMIT = 5;
    private static final int FREE_RECEIPT_LIMIT = 5;

    private final OrderAccessStateRepository accessStateRepository;

    @Override
    public void validateOrderCapability(String businessId, OrderCapability capability) {

        if (businessId == null || businessId.isBlank()) {
            throw new IllegalArgumentException("Business ID is required for access validation");
        }

        if (capability == null) {
            throw new IllegalArgumentException("Order capability is required");
        }

        OrderAccessState accessState = getOrCreate(businessId);

        if (!LIMIT_ENFORCEMENT_ENABLED) {
            return;
        }

        /*
         * UNLIMITED ACCESS: Active Subscription gives unlimited order placement & receipt creation
         */
        if (accessState.isSubscriptionActive()) {
            return;
        }

        if (capability == OrderCapability.ORDER_PLACEMENT) {
            if (accessState.isOrderLimitExceeded() || accessState.getFreeOrdersCount() >= FREE_ORDER_LIMIT) {
                log.warn("Order placement blocked: businessId={} reached free limit of {}", businessId, FREE_ORDER_LIMIT);
                throw new BusinessLimitExceededException(
                        "ORDER_LIMIT_REACHED",
                        "This shop has reached its free order limit (" + FREE_ORDER_LIMIT + " orders). Please ask the shop owner to upgrade their subscription plan to accept more orders.",
                        businessId,
                        "ORDER",
                        FREE_ORDER_LIMIT,
                        accessState.getFreeOrdersCount()
                );
            }
        } else if (capability == OrderCapability.RECEIPT_CREATION) {
            if (accessState.isReceiptLimitExceeded() || accessState.getFreeReceiptsCount() >= FREE_RECEIPT_LIMIT) {
                log.warn("Manual receipt creation blocked: businessId={} reached free limit of {}", businessId, FREE_RECEIPT_LIMIT);
                throw new BusinessLimitExceededException(
                        "RECEIPT_LIMIT_REACHED",
                        "You have reached the free manual receipt limit (" + FREE_RECEIPT_LIMIT + " receipts). Please upgrade your subscription plan to create more receipts.",
                        businessId,
                        "RECEIPT",
                        FREE_RECEIPT_LIMIT,
                        accessState.getFreeReceiptsCount()
                );
            }
        }
    }

    @Override
    @Transactional
    public void recordSuccessfulOrder(String businessId) {
        if (businessId == null || businessId.isBlank()) {
            return;
        }
        OrderAccessState state = getOrCreate(businessId);
        if (state.isSubscriptionActive()) {
            return;
        }
        int newCount = state.getFreeOrdersCount() + 1;
        state.setFreeOrdersCount(newCount);
        if (newCount >= FREE_ORDER_LIMIT) {
            state.setOrderLimitExceeded(true);
            log.info("Order limit exceeded for businessId={}: freeOrdersCount={}", businessId, newCount);
        }
        accessStateRepository.save(state);
    }

    @Override
    @Transactional
    public void recordSuccessfulReceipt(String businessId) {
        if (businessId == null || businessId.isBlank()) {
            return;
        }
        OrderAccessState state = getOrCreate(businessId);
        if (state.isSubscriptionActive()) {
            return;
        }
        int newCount = state.getFreeReceiptsCount() + 1;
        state.setFreeReceiptsCount(newCount);
        if (newCount >= FREE_RECEIPT_LIMIT) {
            state.setReceiptLimitExceeded(true);
            log.info("Receipt limit exceeded for businessId={}: freeReceiptsCount={}", businessId, newCount);
        }
        accessStateRepository.save(state);
    }

    private OrderAccessState getOrCreate(String businessId) {
        return accessStateRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    try {
                        OrderAccessState state = new OrderAccessState();
                        state.setBusinessId(businessId);
                        state.setVerified(false);
                        state.setSubscriptionActive(false);
                        state.setFreeOrdersCount(0);
                        state.setOrderLimitExceeded(false);
                        state.setFreeReceiptsCount(0);
                        state.setReceiptLimitExceeded(false);
                        return accessStateRepository.save(state);
                    } catch (DataIntegrityViolationException ex) {
                        return accessStateRepository.findByBusinessId(businessId).orElseGet(() -> {
                            OrderAccessState s = new OrderAccessState();
                            s.setBusinessId(businessId);
                            return s;
                        });
                    }
                });
    }
}
