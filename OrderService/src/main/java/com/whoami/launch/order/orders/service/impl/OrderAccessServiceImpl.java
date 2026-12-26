package com.whoami.launch.order.orders.service.impl;

import com.whoami.launch.order.enums.OrderCapability;
import com.whoami.launch.order.orders.entity.OrderAccessState;
import com.whoami.launch.order.orders.repository.OrderAccessStateRepository;
import com.whoami.launch.order.orders.repository.OrderRepository;
import com.whoami.launch.order.orders.service.OrderAccessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderAccessServiceImpl implements OrderAccessService {

    private static final boolean LIMIT_ENFORCEMENT_ENABLED = true;
    private static final long FREE_ORDER_LIMIT = 5;
    private static final long FREE_RECEIPT_LIMIT = 5;

    private final OrderAccessStateRepository accessStateRepository;
    private final OrderRepository orderRepository;

    @Override
    public void validateOrderCapability(String businessId, OrderCapability capability) {

        if (businessId == null || businessId.isBlank()) {
            throw new IllegalArgumentException("Business ID is required for access validation");
        }

        if (capability == null) {
            throw new IllegalArgumentException("Order capability is required");
        }

        OrderAccessState accessState = accessStateRepository
                .findByBusinessId(businessId)
                .orElseGet(() -> {
                    try {
                        OrderAccessState state = new OrderAccessState();
                        state.setBusinessId(businessId);
                        state.setVerified(false);
                        state.setSubscriptionActive(false);
                        return accessStateRepository.save(state);
                    } catch (DataIntegrityViolationException ex) {
                        return accessStateRepository.findByBusinessId(businessId).orElseGet(() -> {
                            OrderAccessState s = new OrderAccessState();
                            s.setBusinessId(businessId);
                            return s;
                        });
                    }
                });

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
            long currentOrderCount = orderRepository.countByBusinessId(businessId);
            if (currentOrderCount >= FREE_ORDER_LIMIT) {
                log.warn("Order placement blocked: businessId={} reached free limit of {}", businessId, FREE_ORDER_LIMIT);
                throw new com.locato.exception.BusinessLimitExceededException(
                        "ORDER_LIMIT_REACHED",
                        "This shop has reached its free order limit (" + FREE_ORDER_LIMIT + " orders). Please ask the shop owner to upgrade their subscription plan to accept more orders.",
                        businessId,
                        "ORDER",
                        FREE_ORDER_LIMIT,
                        currentOrderCount
                );
            }
        } else if (capability == OrderCapability.RECEIPT_CREATION) {
            long currentReceiptCount = orderRepository.countByBusinessIdAndFulfillmentType(businessId, "COUNTER_PICKUP");
            if (currentReceiptCount >= FREE_RECEIPT_LIMIT) {
                log.warn("Manual receipt creation blocked: businessId={} reached free limit of {}", businessId, FREE_RECEIPT_LIMIT);
                throw new com.locato.exception.BusinessLimitExceededException(
                        "RECEIPT_LIMIT_REACHED",
                        "You have reached the free manual receipt limit (" + FREE_RECEIPT_LIMIT + " receipts). Please upgrade your subscription plan to create more receipts.",
                        businessId,
                        "RECEIPT",
                        FREE_RECEIPT_LIMIT,
                        currentReceiptCount
                );
            }
        }
    }
}
