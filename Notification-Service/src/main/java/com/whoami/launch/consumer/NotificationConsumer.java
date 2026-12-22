package com.whoami.launch.consumer;

// Trigger rebuild for Notification-Service

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.locato.constants.events.chat.ChatNotificationEvent;
import com.locato.dto.NotificationEvent;
import com.whoami.launch.dto.NotificationRequest;
import com.whoami.launch.enums.NotificationType;
import com.whoami.launch.service.NotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = {"${KAFKA_TOPIC_NOTIFICATION_TOPIC:notification-topic}", "${KAFKA_TOPIC_NOTIFICATION_EVENTS:notification-events}"},
            groupId = "notification-group"
    )
    public void consume(ConsumerRecord<String, Object> record) {
        Object event = record.value();
        log.info("NotificationConsumer received payload: {}", event != null ? event.getClass().getSimpleName() : "null");

        if (event instanceof NotificationEvent ne) {
            NotificationType type = resolveNotificationType(ne.getType());

            NotificationRequest request = NotificationRequest.builder()
                    .userId(ne.getUserId())
                    .title(ne.getTitle())
                    .message(ne.getMessage())
                    .imageUrl(ne.getImageUrl())
                    .targetId(ne.getTargetId())
                    .targetType(ne.getTargetType())
                    .type(type)
                    .sendPush(ne.getSendPush() != null ? ne.getSendPush() : true)
                    .metadataJson(ne.getMetadataJson())
                    .actionsJson(ne.getActionsJson())
                    .deepLink(ne.getDeepLink())
                    .build();

            notificationService.createNotification(request);

        } else if (event instanceof com.whoami.launch.dto.NotificationEvent ne2) {
            NotificationRequest request = NotificationRequest.builder()
                    .userId(ne2.getUserId())
                    .title(ne2.getTitle())
                    .message(ne2.getMessage())
                    .imageUrl(ne2.getImageUrl())
                    .targetId(ne2.getTargetId())
                    .targetType(ne2.getTargetType())
                    .type(ne2.getType() != null ? ne2.getType() : NotificationType.SYSTEM)
                    .sendPush(ne2.getSendPush() != null ? ne2.getSendPush() : true)
                    .metadataJson(ne2.getMetadataJson())
                    .actionsJson(ne2.getActionsJson())
                    .deepLink(ne2.getDeepLink())
                    .build();

            notificationService.createNotification(request);

        } else if (event instanceof ChatNotificationEvent ce) {
            String senderTitle = (ce.getSenderName() != null && !ce.getSenderName().isBlank())
                    ? "Message from " + ce.getSenderName() + " 💬"
                    : "New Chat Message 💬";
            String convId = ce.getConversationId();
            String chatMeta = "{\"eventType\":\"CHAT_MESSAGE\",\"senderId\":\""
                    + (ce.getSenderId() != null ? ce.getSenderId().replace("\"", "\\\"") : "")
                    + "\",\"senderName\":\""
                    + (ce.getSenderName() != null ? ce.getSenderName().replace("\"", "\\\"") : "")
                    + "\"}";

            NotificationRequest request = NotificationRequest.builder()
                    .userId(ce.getReceiverId())
                    .title(senderTitle)
                    .message(ce.getMessagePreview() != null ? ce.getMessagePreview() : "You have a new message")
                    .imageUrl(ce.getSenderImage())
                    .targetId(convId)
                    .targetType("CHAT")
                    .type(NotificationType.CHAT)
                    .sendPush(true)
                    .metadataJson(chatMeta)
                    .deepLink(convId != null && !convId.isBlank() ? "/chat/detail/" + convId : "/chat")
                    .build();

            notificationService.createNotification(request);

        } else if (event instanceof java.util.Map<?, ?> map) {
            try {
                String userId = map.get("userId") != null ? map.get("userId").toString() : null;
                if (userId == null) {
                    userId = map.get("receiverId") != null ? map.get("receiverId").toString() : null;
                }
                if (userId != null && !userId.isBlank()) {
                    String title = map.get("title") != null ? map.get("title").toString() : "Dhondoo Notification";
                    String message = map.get("message") != null ? map.get("message").toString() : "";
                    String targetId = map.get("targetId") != null ? map.get("targetId").toString() : null;
                    String targetType = map.get("targetType") != null ? map.get("targetType").toString() : null;
                    String imageUrl = map.get("imageUrl") != null ? map.get("imageUrl").toString() : null;
                    String deepLink = map.get("deepLink") != null ? map.get("deepLink").toString() : null;
                    String metadataJson = map.get("metadataJson") != null ? map.get("metadataJson").toString() : null;
                    String actionsJson = map.get("actionsJson") != null ? map.get("actionsJson").toString() : null;
                    String typeStr = map.get("type") != null ? map.get("type").toString() : "SYSTEM";
                    NotificationType type = resolveNotificationType(typeStr);

                    Boolean sendPush = true;
                    if (map.containsKey("sendPush")) {
                        Object sp = map.get("sendPush");
                        if (sp instanceof Boolean b) sendPush = b;
                    }

                    NotificationRequest request = NotificationRequest.builder()
                            .userId(userId)
                            .title(title)
                            .message(message)
                            .imageUrl(imageUrl)
                            .targetId(targetId)
                            .targetType(targetType)
                            .type(type)
                            .sendPush(sendPush)
                            .metadataJson(metadataJson)
                            .actionsJson(actionsJson)
                            .deepLink(deepLink)
                            .build();

                    notificationService.createNotification(request);
                }
            } catch (Exception e) {
                log.warn("Failed to parse map notification event: {}", e.getMessage());
            }

        } else if (event instanceof String jsonStr) {
            try {
                JsonNode root = objectMapper.readTree(jsonStr);
                String userId = root.has("userId") ? root.get("userId").asText() : (root.has("receiverId") ? root.get("receiverId").asText() : null);
                if (userId != null && !userId.isBlank()) {
                    String title = root.has("title") ? root.get("title").asText() : "Dhondoo Notification";
                    String message = root.has("message") ? root.get("message").asText() : "";
                    String targetId = root.has("targetId") ? root.get("targetId").asText() : null;
                    String targetType = root.has("targetType") ? root.get("targetType").asText() : null;
                    String imageUrl = root.has("imageUrl") ? root.get("imageUrl").asText() : null;
                    String deepLink = root.has("deepLink") ? root.get("deepLink").asText() : null;
                    String metadataJson = root.has("metadataJson") ? root.get("metadataJson").asText() : null;
                    String actionsJson = root.has("actionsJson") ? root.get("actionsJson").asText() : null;
                    String typeStr = root.has("type") ? root.get("type").asText() : "SYSTEM";
                    NotificationType type = resolveNotificationType(typeStr);
                    boolean sendPush = !root.has("sendPush") || root.get("sendPush").asBoolean(true);

                    NotificationRequest request = NotificationRequest.builder()
                            .userId(userId)
                            .title(title)
                            .message(message)
                            .imageUrl(imageUrl)
                            .targetId(targetId)
                            .targetType(targetType)
                            .type(type)
                            .sendPush(sendPush)
                            .metadataJson(metadataJson)
                            .actionsJson(actionsJson)
                            .deepLink(deepLink)
                            .build();

                    notificationService.createNotification(request);
                }
            } catch (Exception e) {
                log.warn("Failed to parse string notification event: {}", e.getMessage());
            }
        }
    }

    private NotificationType resolveNotificationType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            return NotificationType.SYSTEM;
        }
        String upper = rawType.trim().toUpperCase();
        try {
            return NotificationType.valueOf(upper);
        } catch (Exception ignored) {
        }
        if (upper.startsWith("ORDER")) return NotificationType.ORDER;
        if (upper.startsWith("CHAT")) return NotificationType.CHAT;
        if (upper.startsWith("SHOP") || upper.equals("BUSINESS_VERIFICATION")) return NotificationType.SHOP;
        if (upper.contains("PRODUCT")) return NotificationType.PRODUCT;
        if (upper.contains("SERVICE")) return NotificationType.SERVICE;
        if (upper.contains("REEL")) return NotificationType.REEL;
        if (upper.contains("FOLLOW")) return NotificationType.FOLLOW;
        return NotificationType.SYSTEM;
    }
}
