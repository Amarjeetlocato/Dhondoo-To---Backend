package com.whoami.launch.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.locato.constants.events.billing.PaymentCompletedEvent;
import com.locato.constants.events.billing.PaymentFailedEvent;
import com.locato.constants.events.billing.RefundCompletedEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.launch.dto.NotificationRequest;
import com.whoami.launch.enums.NotificationType;
import com.whoami.launch.service.NotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class BillingEventConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_BILLING_EVENTS:billing-events}",
            groupId = "notification-group"
    )
    public void consumeBillingEvent(ConsumerRecord<String, Object> record) {
        Object event = record.value();
        log.info("BillingEventConsumer received payload: {}", event != null ? event.getClass().getSimpleName() : "null");

        try {
            if (event instanceof PaymentCompletedEvent pce) {
                handlePaymentCompleted(pce.getCustomerId(), pce.getAmount() != null ? pce.getAmount().toString() : "0", pce.getTransactionId());
            } else if (event instanceof PaymentFailedEvent pfe) {
                handlePaymentFailed(pfe.getCustomerId(), pfe.getAmount() != null ? pfe.getAmount().toString() : "0", pfe.getReason(), pfe.getTransactionId());
            } else if (event instanceof RefundCompletedEvent rce) {
                handleRefundCompleted(rce.getCustomerId(), rce.getAmount() != null ? rce.getAmount().toString() : "0", rce.getTransactionId());
            } else {
                // Outbox sends JSON string or Jackson deserializes to Map
                JsonNode root;
                if (event instanceof String str) {
                    root = objectMapper.readTree(str);
                } else {
                    root = objectMapper.valueToTree(event);
                }

                if (root != null && root.has("eventType")) {
                    String eventType = root.get("eventType").asText();
                    String customerId = root.has("customerId") ? root.get("customerId").asText() : null;
                    String amount = root.has("amount") ? root.get("amount").asText() : "0";
                    String txId = root.has("transactionId") ? root.get("transactionId").asText() : "";
                    String reason = root.has("reason") ? root.get("reason").asText() : "";

                    if (customerId != null && !customerId.isBlank()) {
                        switch (eventType) {
                            case "PAYMENT_COMPLETED" -> handlePaymentCompleted(customerId, amount, txId);
                            case "PAYMENT_FAILED" -> handlePaymentFailed(customerId, amount, reason, txId);
                            case "REFUND_COMPLETED" -> handleRefundCompleted(customerId, amount, txId);
                            default -> log.debug("Unhandled billing event type: {}", eventType);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error processing billing event in Notification-Service: {}", e.getMessage(), e);
        }
    }

    private void handlePaymentCompleted(String customerId, String amount, String transactionId) {
        String metadataJson = "{\"eventType\":\"PAYMENT_COMPLETED\",\"transactionId\":\""
                + (transactionId != null ? transactionId.replace("\"", "\\\"") : "")
                + "\",\"amount\":\""
                + (amount != null ? amount.replace("\"", "\\\"") : "0")
                + "\"}";

        NotificationRequest request = NotificationRequest.builder()
                .userId(customerId)
                .title("Payment Successful 💳")
                .message("Your payment of ₹" + amount + " was completed successfully.")
                .targetId(transactionId)
                .targetType("PAYMENT")
                .type(NotificationType.ORDER)
                .metadataJson(metadataJson)
                .sendPush(true)
                .deepLink("/orders")
                .build();

        notificationService.createNotification(request);
    }

    private void handlePaymentFailed(String customerId, String amount, String reason, String transactionId) {
        String metadataJson = "{\"eventType\":\"PAYMENT_FAILED\",\"transactionId\":\""
                + (transactionId != null ? transactionId.replace("\"", "\\\"") : "")
                + "\",\"amount\":\""
                + (amount != null ? amount.replace("\"", "\\\"") : "0")
                + "\"}";

        NotificationRequest request = NotificationRequest.builder()
                .userId(customerId)
                .title("Payment Failed ⚠️")
                .message("Payment of ₹" + amount + " failed. " + (reason != null && !reason.isBlank() ? reason : "Please retry."))
                .targetId(transactionId)
                .targetType("PAYMENT")
                .type(NotificationType.ORDER)
                .metadataJson(metadataJson)
                .sendPush(true)
                .deepLink("/orders")
                .build();

        notificationService.createNotification(request);
    }

    private void handleRefundCompleted(String customerId, String amount, String transactionId) {
        String metadataJson = "{\"eventType\":\"REFUND_COMPLETED\",\"transactionId\":\""
                + (transactionId != null ? transactionId.replace("\"", "\\\"") : "")
                + "\",\"amount\":\""
                + (amount != null ? amount.replace("\"", "\\\"") : "0")
                + "\"}";

        NotificationRequest request = NotificationRequest.builder()
                .userId(customerId)
                .title("Refund Processed 🔄")
                .message("A refund of ₹" + amount + " has been initiated for transaction: " + transactionId)
                .targetId(transactionId)
                .targetType("REFUND")
                .type(NotificationType.ORDER)
                .metadataJson(metadataJson)
                .sendPush(true)
                .deepLink("/orders")
                .build();

        notificationService.createNotification(request);
    }
}
