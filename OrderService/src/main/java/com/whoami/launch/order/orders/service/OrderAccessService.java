package com.whoami.launch.order.orders.service;

import com.whoami.launch.order.enums.OrderCapability;

public interface OrderAccessService {

    void validateOrderCapability(String businessId, OrderCapability capability);

    void recordSuccessfulOrder(String businessId);

    void recordSuccessfulReceipt(String businessId);
}
