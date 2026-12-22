package com.whoami.launch.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.locato.constants.events.reel.ReelCreatedEvent;
import com.locato.constants.events.reel.ReelDeletedEvent;
import com.locato.constants.events.reel.ReelUpdatedEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.launch.service.NotificationService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ReelEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_REEL_EVENTS:reel-events}",
            groupId = "notification-group"
    )
    public void consume(Object event) {

        if (event instanceof ReelCreatedEvent e) {
            notificationService.handleReelCreated(e);
        }

        else if (event instanceof ReelUpdatedEvent e) {
            notificationService.handleReelUpdated(e);
        }

        else if (event instanceof ReelDeletedEvent e) {
            notificationService.handleReelDeleted(e);
        }

        else if (event instanceof java.util.Map<?, ?> map) {
            String eventType = map.get("eventType") != null ? map.get("eventType").toString() : null;
            String userId = map.get("userId") != null ? map.get("userId").toString() : null;
            String reelId = map.get("reelId") != null ? map.get("reelId").toString() : null;
            String businessName = map.get("businessName") != null ? map.get("businessName").toString() : "Dhondoo";

            if (userId != null && reelId != null) {
                if ("REEL_DELETED".equals(eventType)) {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Reel Deleted 🗑️")
                                    .message("Your reel was deleted.")
                                    .targetId(reelId)
                                    .targetType("REEL")
                                    .type(com.whoami.launch.enums.NotificationType.REEL)
                                    .sendPush(true)
                                    .deepLink("/account")
                                    .build()
                    );
                } else if ("REEL_UPDATED".equals(eventType)) {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Reel Updated 🎬")
                                    .message("Your reel for '" + businessName + "' was updated.")
                                    .targetId(reelId)
                                    .targetType("REEL")
                                    .type(com.whoami.launch.enums.NotificationType.REEL)
                                    .sendPush(true)
                                    .deepLink("/reels?reelId=" + reelId)
                                    .build()
                    );
                } else {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Reel Created 🎬")
                                    .message("Your reel for '" + businessName + "' has been created successfully.")
                                    .targetId(reelId)
                                    .targetType("REEL")
                                    .type(com.whoami.launch.enums.NotificationType.REEL)
                                    .sendPush(true)
                                    .deepLink("/reels?reelId=" + reelId)
                                    .build()
                    );
                }
            }
        }
    }

}
