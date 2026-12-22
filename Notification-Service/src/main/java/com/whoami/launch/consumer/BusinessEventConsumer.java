package com.whoami.launch.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.locato.constants.events.business.BusinessCreatedEvent;
import com.locato.constants.events.business.BusinessDeletedEvent;
import com.locato.constants.events.business.BusinessStatusChangedEvent;
import com.locato.constants.events.business.BusinessUpdatedEvent;
import com.locato.constants.events.businessoperation.DocumentApprovedEvent;
import com.locato.constants.events.businessoperation.DocumentRejectedEvent;
import com.locato.constants.events.businessoperation.VerificationApprovedEvent;
import com.locato.constants.events.businessoperation.VerificationRejectedEvent;
import com.locato.constants.events.businessoperation.VerificationReuploadRequiredEvent;
import com.locato.constants.events.chat.ChatNotificationEvent;
import com.whoami.launch.service.NotificationService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BusinessEventConsumer {

    private final 	NotificationService notificationService;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_BUSINESS_EVENTS:business-events}",
            groupId = "notification-group"
    )
    public void consume(ConsumerRecord<String, Object> record) {

        Object event = record.value();

        System.out.println("========== MESSAGE RECEIVED ==========");
        System.out.println("Payload = " + event.getClass().getSimpleName());

        if (event instanceof BusinessCreatedEvent e) {
            notificationService.handleBusinessCreated(e);

        } else if (event instanceof BusinessUpdatedEvent e) {
            notificationService.handleBusinessUpdated(e);

        } else if (event instanceof BusinessDeletedEvent  e) {
            notificationService.handleBusinessDeleted(e);

        } else if (event instanceof BusinessStatusChangedEvent e) {
            notificationService.handleBusinessStatusChanged(e);

        } else if (event instanceof java.util.Map<?, ?> map) {
            String eventType = map.get("eventType") != null ? map.get("eventType").toString() : null;
            String userId = map.get("userId") != null ? map.get("userId").toString() : null;
            String businessName = map.get("businessName") != null ? map.get("businessName").toString() : "Your Shop";
            String businessId = map.get("businessId") != null ? map.get("businessId").toString() : null;
            if (userId != null) {
                String shopDeepLink = (businessId != null && !businessId.isBlank()) ? "/shop/" + businessId : "/account";
                if ("BUSINESS_CREATED".equals(eventType) || "SHOP_CREATED".equals(eventType)) {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Shop Created 🎉")
                                    .message("Congratulations! Your shop '" + businessName + "' was created successfully.")
                                    .targetId(businessId)
                                    .targetType("SHOP")
                                    .type(com.whoami.launch.enums.NotificationType.SHOP)
                                    .sendPush(true)
                                    .deepLink(shopDeepLink)
                                    .build()
                    );
                } else if ("BUSINESS_STATUS_CHANGED".equals(eventType)) {
                    String status = map.get("businessStatus") != null
                            ? map.get("businessStatus").toString()
                            : (map.get("status") != null ? map.get("status").toString() : "Updated");
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Shop Status Updated 🏪")
                                    .message("Your shop '" + businessName + "' status has been updated to: " + status)
                                    .targetId(businessId)
                                    .targetType("SHOP")
                                    .type(com.whoami.launch.enums.NotificationType.SHOP)
                                    .sendPush(true)
                                    .deepLink(shopDeepLink)
                                    .build()
                    );
                } else if ("BUSINESS_DELETED".equals(eventType)) {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Shop Deleted 🗑️")
                                    .message("Your shop '" + businessName + "' has been removed.")
                                    .targetId(businessId)
                                    .targetType("SHOP")
                                    .type(com.whoami.launch.enums.NotificationType.SHOP)
                                    .sendPush(true)
                                    .deepLink("/account")
                                    .build()
                    );
                }
            }
        } else {
            System.out.println("Unknown event: " + event.getClass());
        }
    }
    
    @KafkaListener(
            topics = "${KAFKA_TOPIC_CHAT_EVENTS:chat-events}",
            groupId = "notification-group"
        )
        public void consumeChatNotification(
                ChatNotificationEvent event) {

        if (event != null && event.getReceiverId() != null) {
            String title = (event.getSenderName() != null && !event.getSenderName().isBlank())
                    ? "Message from " + event.getSenderName() + " 💬"
                    : "New Chat Message 💬";
            String convId = event.getConversationId();
            String senderId = event.getSenderId() != null ? event.getSenderId().replace("\"", "\\\"") : "";
            String senderName = event.getSenderName() != null ? event.getSenderName().replace("\"", "\\\"") : "";
            String chatMeta = "{\"eventType\":\"CHAT_MESSAGE\",\"senderId\":\""
                    + senderId
                    + "\",\"senderName\":\""
                    + senderName
                    + "\"}";

            com.whoami.launch.dto.NotificationRequest request = com.whoami.launch.dto.NotificationRequest.builder()
                    .userId(event.getReceiverId())
                    .title(title)
                    .message(event.getMessagePreview() != null ? event.getMessagePreview() : "You have a new message")
                    .imageUrl(event.getSenderImage())
                    .targetId(convId)
                    .targetType("CHAT")
                    .type(com.whoami.launch.enums.NotificationType.CHAT)
                    .metadataJson(chatMeta)
                    .sendPush(true)
                    .deepLink(convId != null && !convId.isBlank() ? "/chat/detail/" + convId : "/chat")
                    .build();

            notificationService.createNotification(request);
        }
    }

    @KafkaListener(
            topics = "${KAFKA_TOPIC_BUSINESS_OPERATION_EVENTS:business-operation-events}",
            groupId = "notification-group"
    )
    public void consumeBusinessOperationEvent(ConsumerRecord<String, Object> record) {

        Object event = record.value();

        System.out.println("========== BUSINESS OPERATION EVENT RECEIVED ==========");
        System.out.println("Payload = " + event.getClass().getSimpleName());

        if (event instanceof DocumentApprovedEvent e) {
            notificationService.handleDocumentApproved(e);

        } else if (event instanceof DocumentRejectedEvent e) {
            notificationService.handleDocumentRejected(e);

        } else if (event instanceof VerificationApprovedEvent e) {
            notificationService.handleVerificationApproved(e);

        } else if (event instanceof VerificationRejectedEvent e) {
            notificationService.handleVerificationRejected(e);

        } else if (event instanceof VerificationReuploadRequiredEvent e) {
            notificationService.handleVerificationReuploadRequired(e);

        } else {
            System.out.println("Unknown business operation event: " + event.getClass());
        }
    }
}
