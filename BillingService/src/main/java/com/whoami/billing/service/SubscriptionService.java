package com.whoami.billing.service;

import java.util.List;
import java.util.UUID;

import com.whoami.billing.domain.entity.PaymentGateway;
import com.whoami.billing.dto.response.SubscriptionResponse;

public interface SubscriptionService {
    SubscriptionResponse activateOrExtend(String customerId, String planType);
    SubscriptionResponse activateOrExtend(String customerId, String planType, PaymentGateway gateway);
    SubscriptionResponse getById(UUID id);
    List<SubscriptionResponse> getByCustomerId(String customerId);
    SubscriptionResponse pause(UUID subscriptionId);
    SubscriptionResponse cancel(UUID subscriptionId);
    SubscriptionResponse expire(UUID subscriptionId);
}
