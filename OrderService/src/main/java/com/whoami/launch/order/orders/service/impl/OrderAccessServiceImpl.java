package com.whoami.launch.order.orders.service.impl;

import com.whoami.launch.order.enums.OrderCapability;
import com.whoami.launch.order.orders.entity.OrderAccessState;
import com.whoami.launch.order.orders.repository.OrderAccessStateRepository;
import com.whoami.launch.order.orders.repository.OrderRepository;
import com.whoami.launch.order.orders.service.OrderAccessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderAccessServiceImpl implements OrderAccessService {

    private static final boolean LIMIT_ENFORCEMENT_ENABLED = true;
    private static final long FREE_ORDER_LIMIT = 10;
    private static final long FREE_RECEIPT_LIMIT = 5;

    private final OrderAccessStateRepository accessStateRepository;
    private final OrderRepository orderRepository;
    private final RestTemplate restTemplate = new RestTemplate();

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
                    OrderAccessState state = new OrderAccessState();
                    state.setBusinessId(businessId);
                    state.setVerified(false);
                    state.setSubscriptionActive(false);
                    return state;
                });

        boolean stateChanged = false;

        // Auto-sync 1: Check verification status from BusinessOperationService
        if (!accessState.isVerified()) {
            String[] verifUrls = {
                    "http://business-operation-service-dev-business-operation-service.platform-dev.svc.cluster.local:8090/api/business-operations/verifications/" + businessId,
                    "http://business-operation-service-business-operation-service.platform.svc.cluster.local:8090/api/business-operations/verifications/" + businessId,
                    "http://localhost:8090/api/business-operations/verifications/" + businessId
            };

            for (String verifUrl : verifUrls) {
                try {
                    ResponseEntity<Map> verifRes = restTemplate.getForEntity(verifUrl, Map.class);
                    if (verifRes.getStatusCode().is2xxSuccessful() && verifRes.getBody() != null) {
                        String status = (String) verifRes.getBody().get("verificationStatus");
                        if ("VERIFICATION_APPROVED".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status)) {
                            accessState.setVerified(true);
                            stateChanged = true;
                            log.info("Auto-synced verification status to true for businessId={} via {}", businessId, verifUrl);
                            break;
                        }
                    }
                } catch (Exception e) {
                    log.debug("Verification check failed for {}: {}", verifUrl, e.getMessage());
                }
            }
        }

        // Auto-sync 2: Check subscription status from BillingService
        if (!accessState.isSubscriptionActive()) {
            String[] billingUrls = {
                    "http://billing-service-dev-billing-service.platform-dev.svc.cluster.local:8089/api/billing/subscriptions/customer/" + businessId,
                    "http://billing-service-billing-service.platform.svc.cluster.local:8089/api/billing/subscriptions/customer/" + businessId,
                    "http://localhost:8089/api/billing/subscriptions/customer/" + businessId
            };

            for (String billingUrl : billingUrls) {
                try {
                    ResponseEntity<List> billingRes = restTemplate.getForEntity(billingUrl, List.class);
                    if (billingRes.getStatusCode().is2xxSuccessful() && billingRes.getBody() != null) {
                        for (Object obj : billingRes.getBody()) {
                            if (obj instanceof Map map) {
                                String status = (String) map.get("status");
                                if ("ACTIVE".equalsIgnoreCase(status)) {
                                    accessState.setSubscriptionActive(true);
                                    stateChanged = true;
                                    log.info("Auto-synced subscription status to active for businessId={} via {}", businessId, billingUrl);
                                    break;
                                }
                            }
                        }
                        if (accessState.isSubscriptionActive()) break;
                    }
                } catch (Exception e) {
                    log.debug("Billing check failed for {}: {}", billingUrl, e.getMessage());
                }
            }
        }

        if (stateChanged || accessState.getId() == null) {
            try {
                accessState = accessStateRepository.save(accessState);
            } catch (DataIntegrityViolationException ex) {
                log.warn("Concurrent OrderAccessState creation for businessId={}: {}", businessId, ex.getMessage());
                accessState = accessStateRepository.findByBusinessId(businessId).orElse(accessState);
            } catch (Exception ex) {
                log.warn("Could not save OrderAccessState for businessId={}: {}", businessId, ex.getMessage());
            }
        }

        if (!LIMIT_ENFORCEMENT_ENABLED) {
            return;
        }

        // Unlimited access for Verified + Active Subscription
        if (accessState.isVerified() && accessState.isSubscriptionActive()) {
            return;
        }

        if (capability == OrderCapability.ORDER_PLACEMENT) {
            long currentOrderCount = orderRepository.countByBusinessId(businessId);
            if (currentOrderCount >= FREE_ORDER_LIMIT && !accessState.isSubscriptionActive()) {
                log.warn("Order placement blocked: businessId={} reached free limit of {}", businessId, FREE_ORDER_LIMIT);
                throw new IllegalStateException(
                        "This shop has reached its free order limit (" + FREE_ORDER_LIMIT + " orders). Please ask the shop owner to upgrade their subscription plan."
                );
            }
        } else if (capability == OrderCapability.RECEIPT_CREATION) {
            long currentReceiptCount = orderRepository.countByBusinessIdAndFulfillmentType(businessId, "COUNTER_PICKUP");
            if (currentReceiptCount >= FREE_RECEIPT_LIMIT && !accessState.isSubscriptionActive()) {
                log.warn("Manual receipt creation blocked: businessId={} reached free limit of {}", businessId, FREE_RECEIPT_LIMIT);
                throw new IllegalStateException(
                        "You have reached the free manual receipt limit (" + FREE_RECEIPT_LIMIT + " receipts). Please upgrade your subscription plan to create more receipts."
                );
            }
        }
    }
}
