package com.whoami.billing.kafka;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.locato.constants.events.billing.BillingCreatedEvent;
import com.locato.constants.events.billing.PaymentCompletedEvent;
import com.locato.constants.events.billing.PaymentFailedEvent;
import com.locato.constants.events.billing.RefundCompletedEvent;
import com.locato.constants.events.businessoperation.BusinessOperationEventType;
import com.locato.constants.events.businessoperation.CapabilityDisabledEvent;
import com.locato.constants.events.businessoperation.CapabilityEnabledEvent;
import com.locato.constants.events.businessoperation.VerificationApprovedEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.billing.domain.entity.OutboxEvent;
import com.whoami.billing.service.OutboxService;

import lombok.RequiredArgsConstructor;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingEventProducer {

    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    public void publishBillingCreated(BillingCreatedEvent event) {
        saveOutboxEvent(
                "BillingTransaction",
                event.getTransactionId(),
                "BILLING_CREATED",
                KafkaTopics.BILLING_EVENTS,
                event
        );
    }

    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        saveOutboxEvent(
                "Payment",
                event.getTransactionId(),
                "PAYMENT_COMPLETED",
                KafkaTopics.BILLING_EVENTS,
                event
        );
    }

    public void publishPaymentFailed(PaymentFailedEvent event) {
        saveOutboxEvent(
                "Payment",
                event.getTransactionId(),
                "PAYMENT_FAILED",
                KafkaTopics.BILLING_EVENTS,
                event
        );
    }

    public void publishRefundCompleted(RefundCompletedEvent event) {
        saveOutboxEvent(
                "Refund",
                event.getTransactionId(),
                "REFUND_COMPLETED",
                KafkaTopics.BILLING_EVENTS,
                event
        );
    }

    public void publishVerificationApproved(String businessId, String paymentId) {
        VerificationApprovedEvent event = VerificationApprovedEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType(BusinessOperationEventType.VERIFICATION_APPROVED)
                .eventVersion(1)
                .source("BillingService")
                .occurredAt(LocalDateTime.now())
                .correlationId(paymentId)
                .businessId(businessId)
                .verificationId(paymentId)
                .performedBy("SYSTEM")
                .performedByRole("SYSTEM")
                .description("Verification approved via BillingService payment")
                .build();

        saveOutboxEvent(
                "Business",
                businessId,
                "VERIFICATION_APPROVED",
                KafkaTopics.BUSINESS_OPERATION_EVENTS,
                event
        );
    }

    public void publishCapabilityEnabled(String businessId, String capabilityType, String paymentId) {
        CapabilityEnabledEvent event = CapabilityEnabledEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType(BusinessOperationEventType.CAPABILITY_ENABLED)
                .eventVersion(1)
                .source("BillingService")
                .occurredAt(LocalDateTime.now())
                .correlationId(paymentId)
                .businessId(businessId)
                .capabilityId(paymentId)
                .capabilityType(capabilityType)
                .performedBy("SYSTEM")
                .performedByRole("SYSTEM")
                .description(capabilityType + " enabled via BillingService payment")
                .build();

        saveOutboxEvent(
                "Business",
                businessId,
                "CAPABILITY_ENABLED",
                KafkaTopics.BUSINESS_OPERATION_EVENTS,
                event
        );
    }

    public void publishCapabilityDisabled(String businessId, String capabilityType, String subscriptionId) {
        CapabilityDisabledEvent event = CapabilityDisabledEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType(BusinessOperationEventType.CAPABILITY_DISABLED)
                .eventVersion(1)
                .source("BillingService")
                .occurredAt(LocalDateTime.now())
                .correlationId(subscriptionId)
                .businessId(businessId)
                .capabilityId(subscriptionId)
                .capabilityType(capabilityType)
                .performedBy("SYSTEM")
                .performedByRole("SYSTEM")
                .reason("Subscription expired")
                .build();

        saveOutboxEvent(
                "Business",
                businessId,
                "CAPABILITY_DISABLED",
                KafkaTopics.BUSINESS_OPERATION_EVENTS,
                event
        );
    }

    private void saveOutboxEvent(
            String aggregateType,
            String aggregateId,
            String eventType,
            String topic,
            Object event
    ) {

        try {

            String payload =
                    objectMapper.writeValueAsString(event);

            OutboxEvent outboxEvent =
                    OutboxEvent.builder()
                            .aggregateType(aggregateType)
                            .aggregateId(aggregateId)
                            .eventType(eventType)
                            .topic(topic)
                            .payload(payload)
                            .build();

            outboxService.save(outboxEvent);

        } catch (JsonProcessingException e) {

            throw new IllegalStateException(
                    "Failed to serialize " + eventType + " event",
                    e
            );
        }
    }
}