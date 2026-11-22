package com.whoami.launch.consumer;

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
            topics = {"notification-topic", "notification-events"},
            groupId = "notification-group"
    )
    public void consume(ConsumerRecord<String, Object> record) {
        Object event = record.value();
        log.info("NotificationConsumer received payload: {}", event != null ? event.getClass().getSimpleName() : "null");

        if (event instanceof NotificationEvent ne) {
            NotificationType type = NotificationType.SYSTEM;
            if (ne.getType() != null) {
                try {
                    type = NotificationType.valueOf(ne.getType().toUpperCase());
                } catch (Exception ignored) {
                }
            }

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
            NotificationRequest request = NotificationRequest.builder()
                    .userId(ce.getReceiverId())
                    .title("New Chat Message 💬")
                    .message(ce.getMessagePreview())
                    .imageUrl(ce.getSenderImage())
                    .targetId(ce.getConversationId())
                    .targetType("CHAT")
                    .type(NotificationType.CHAT)
                    .sendPush(true)
                    .deepLink("/chat/" + ce.getConversationId())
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
                    String typeStr = map.get("type") != null ? map.get("type").toString() : "SYSTEM";
                    NotificationType type = NotificationType.SYSTEM;
                    try {
                        type = NotificationType.valueOf(typeStr.toUpperCase());
                    } catch (Exception ignored) {
                    }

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
                    String typeStr = root.has("type") ? root.get("type").asText() : "SYSTEM";
                    NotificationType type = NotificationType.SYSTEM;
                    try {
                        type = NotificationType.valueOf(typeStr.toUpperCase());
                    } catch (Exception ignored) {
                    }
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
                            .deepLink(deepLink)
                            .build();

                    notificationService.createNotification(request);
                }
            } catch (Exception e) {
                log.warn("Failed to parse string notification event: {}", e.getMessage());
            }
        }
    }
}
