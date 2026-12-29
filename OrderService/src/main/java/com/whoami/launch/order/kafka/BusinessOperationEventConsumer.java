package com.whoami.launch.order.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.locato.constants.events.businessoperation.CapabilityDisabledEvent;
import com.locato.constants.events.businessoperation.CapabilityEnabledEvent;
import com.locato.constants.events.businessoperation.CapabilitySuspendedEvent;
import com.locato.constants.events.businessoperation.VerificationApprovedEvent;
import com.locato.constants.events.businessoperation.VerificationRejectedEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.launch.order.orders.entity.OrderAccessState;
import com.whoami.launch.order.orders.repository.OrderAccessStateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class BusinessOperationEventConsumer {

    private final OrderAccessStateRepository accessStateRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_BUSINESS_OPERATION_EVENTS:business-operation-events}",
            groupId = "${spring.kafka.consumer.group-id:order-business-operation-group}"
    )
    @Transactional
    public void consume(Object payload) {

        Object event = (payload instanceof ConsumerRecord<?, ?> record) ? record.value() : payload;

        if (event instanceof Map<?, ?> map) {
            Object eventTypeObj = map.get("eventType");
            String eventTypeStr = eventTypeObj != null ? eventTypeObj.toString() : "";

            if ("VERIFICATION_APPROVED".equalsIgnoreCase(eventTypeStr)) {
                event = objectMapper.convertValue(map, VerificationApprovedEvent.class);
            } else if ("VERIFICATION_REJECTED".equalsIgnoreCase(eventTypeStr)) {
                event = objectMapper.convertValue(map, VerificationRejectedEvent.class);
            } else if ("CAPABILITY_ENABLED".equalsIgnoreCase(eventTypeStr)) {
                event = objectMapper.convertValue(map, CapabilityEnabledEvent.class);
            } else if ("CAPABILITY_DISABLED".equalsIgnoreCase(eventTypeStr)) {
                event = objectMapper.convertValue(map, CapabilityDisabledEvent.class);
            } else if ("CAPABILITY_SUSPENDED".equalsIgnoreCase(eventTypeStr)) {
                event = objectMapper.convertValue(map, CapabilitySuspendedEvent.class);
            }
        }

        log.info("OrderService received business operation event: {}", event != null ? event.getClass().getSimpleName() : "null");

        if (event instanceof VerificationApprovedEvent verificationEvent) {
            updateVerification(verificationEvent.getBusinessId(), true);
            log.info("OrderService: Business verification approved for businessId={}", verificationEvent.getBusinessId());

        } else if (event instanceof VerificationRejectedEvent verificationEvent) {
            updateVerification(verificationEvent.getBusinessId(), false);
            log.info("OrderService: Business verification rejected for businessId={}", verificationEvent.getBusinessId());

        } else if (event instanceof CapabilityEnabledEvent capabilityEvent) {
            if ("SUBSCRIPTION".equalsIgnoreCase(capabilityEvent.getCapabilityType())) {
                updateSubscription(capabilityEvent.getBusinessId(), true);
                log.info("OrderService: Subscription ENABLED for businessId={}", capabilityEvent.getBusinessId());
            }

        } else if (event instanceof CapabilityDisabledEvent capabilityEvent) {
            if ("SUBSCRIPTION".equalsIgnoreCase(capabilityEvent.getCapabilityType())) {
                updateSubscription(capabilityEvent.getBusinessId(), false);
                log.info("OrderService: Subscription EXPIRED/DISABLED for businessId={}. Access features instantly restricted.", capabilityEvent.getBusinessId());
            }

        } else if (event instanceof CapabilitySuspendedEvent capabilityEvent) {
            if ("SUBSCRIPTION".equalsIgnoreCase(capabilityEvent.getCapabilityType())) {
                updateSubscription(capabilityEvent.getBusinessId(), false);
                log.info("OrderService: Subscription SUSPENDED for businessId={}. Access features restricted.", capabilityEvent.getBusinessId());
            }
        }
    }

    private void updateVerification(String businessId, boolean verified) {
        OrderAccessState state = getOrCreate(businessId);
        state.setVerified(verified);
        accessStateRepository.save(state);
    }

    private void updateSubscription(String businessId, boolean active) {
        OrderAccessState state = getOrCreate(businessId);
        state.setSubscriptionActive(active);
        // Reset counter and limit flags when subscription changes (enabled or expired)
        state.setFreeOrdersCount(0);
        state.setOrderLimitExceeded(false);
        state.setFreeReceiptsCount(0);
        state.setReceiptLimitExceeded(false);
        accessStateRepository.save(state);
    }

    private OrderAccessState getOrCreate(String businessId) {
        return accessStateRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    OrderAccessState state = new OrderAccessState();
                    state.setBusinessId(businessId);
                    return state;
                });
    }
}