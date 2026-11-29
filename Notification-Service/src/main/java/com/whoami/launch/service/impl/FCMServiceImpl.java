package com.whoami.launch.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.ApnsConfig;
import com.google.firebase.messaging.Aps;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import com.whoami.launch.dto.NotificationResponse;
import com.whoami.launch.service.DeviceTokenService;
import com.whoami.launch.service.FCMService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@ConditionalOnBean(FirebaseMessaging.class)
public class FCMServiceImpl implements FCMService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final FirebaseMessaging firebaseMessaging;
    private final DeviceTokenService deviceTokenService;

    public FCMServiceImpl(
            FirebaseMessaging firebaseMessaging,
            DeviceTokenService deviceTokenService) {

        this.firebaseMessaging = firebaseMessaging;
        this.deviceTokenService = deviceTokenService;
    }

    @Override
    public CompletableFuture<Boolean> sendPushNotificationToUser(
            String userId,
            NotificationResponse notification) {

        return CompletableFuture.supplyAsync(() -> {

            try {

                var deviceTokens =
                        deviceTokenService
                                .getActiveDeviceTokens(userId);

                if (deviceTokens.isEmpty()) {

                    log.warn(
                            "No active device tokens found for user: {}",
                            userId
                    );

                    return false;
                }

                for (var token : deviceTokens) {

                    sendPushNotificationToToken(
                            token.getDeviceToken(),
                            token.getDeviceType(),
                            notification
                    );
                }

                return true;

            } catch (Exception e) {

                log.error(
                        "Error sending push notification to user: {}",
                        userId,
                        e
                );

                return false;
            }
        });
    }

    @Override
    public void sendPushNotificationToToken(
            String deviceToken,
            NotificationResponse notification) {
        sendPushNotificationToToken(deviceToken, "ANDROID", notification);
    }

    private void sendPushNotificationToToken(
            String deviceToken,
            String deviceType,
            NotificationResponse notification) {

        try {
            Map<String, String> dataPayload = buildDataPayload(notification);
            boolean isWebOrIos = "WEB".equalsIgnoreCase(deviceType) || "IOS".equalsIgnoreCase(deviceType);

            Message.Builder builder = Message.builder()
                    .putAllData(dataPayload)
                    .setAndroidConfig(
                            AndroidConfig.builder()
                                    .setPriority(AndroidConfig.Priority.HIGH)
                                    .build()
                    )
                    .setToken(deviceToken);

            // IMPORTANT: For Android mobile apps using AwesomeNotifications, omit top-level
            // Notification block so firebaseMessagingBackgroundHandler renders Rich UI
            // (BigPicture, LargeIcon, Messaging, Quick Actions) in background & terminated states.
            if (isWebOrIos) {
                Notification.Builder notifBuilder = Notification.builder()
                        .setTitle(notification.getTitle())
                        .setBody(notification.getMessage());
                String imageUrl = nonEmpty(notification.getImageUrl());
                if (imageUrl != null && imageUrl.startsWith("http")) {
                    notifBuilder.setImage(imageUrl);
                }
                builder.setNotification(notifBuilder.build());
                if ("IOS".equalsIgnoreCase(deviceType)) {
                    builder.setApnsConfig(
                            ApnsConfig.builder()
                                    .setAps(Aps.builder().setMutableContent(true).setSound("default").build())
                                    .build()
                    );
                }
            }

            String messageId = firebaseMessaging.send(builder.build());

            log.info(
                    "Successfully sent notification. " +
                    "notificationId={}, deviceType={}, messageId={}, token={}",
                    notification.getNotificationId(),
                    deviceType,
                    messageId,
                    deviceToken
            );

        } catch (Exception e) {

            log.error(
                    "Error sending push notification. " +
                    "notificationId={}, token={}",
                    notification.getNotificationId(),
                    deviceToken,
                    e
            );

            deviceTokenService
                    .deactivateDeviceTokenByString(
                            deviceToken
                    );
        }
    }

    @Override
    public CompletableFuture<Boolean> sendPushNotificationToUsers(
            List<String> userIds,
            NotificationResponse notification) {

        return CompletableFuture.supplyAsync(() -> {

            try {

                var deviceTokens =
                        deviceTokenService
                                .getActiveDeviceTokensForUsers(
                                        userIds
                                );

                if (deviceTokens.isEmpty()) {

                    log.warn(
                            "No active device tokens found for users"
                    );

                    return false;
                }

                List<String> mobileAndroidTokens = deviceTokens.stream()
                        .filter(t -> !"WEB".equalsIgnoreCase(t.getDeviceType()) && !"IOS".equalsIgnoreCase(t.getDeviceType()))
                        .map(t -> t.getDeviceToken())
                        .toList();

                List<String> webOrIosTokens = deviceTokens.stream()
                        .filter(t -> "WEB".equalsIgnoreCase(t.getDeviceType()) || "IOS".equalsIgnoreCase(t.getDeviceType()))
                        .map(t -> t.getDeviceToken())
                        .toList();

                if (!mobileAndroidTokens.isEmpty()) {
                    sendMulticastNotification(mobileAndroidTokens, notification, false);
                }
                if (!webOrIosTokens.isEmpty()) {
                    sendMulticastNotification(webOrIosTokens, notification, true);
                }

                return true;

            } catch (Exception e) {

                log.error(
                        "Error sending multicast push notification",
                        e
                );

                return false;
            }
        });
    }

    private void sendMulticastNotification(
            List<String> deviceTokens,
            NotificationResponse notification,
            boolean includeNotificationBlock) {

        try {
            Map<String, String> dataPayload = buildDataPayload(notification);

            MulticastMessage.Builder builder =
                    MulticastMessage.builder()
                            .putAllData(dataPayload)
                            .setAndroidConfig(
                                    AndroidConfig.builder()
                                            .setPriority(AndroidConfig.Priority.HIGH)
                                            .build()
                            );

            if (includeNotificationBlock) {
                Notification.Builder notifBuilder = Notification.builder()
                        .setTitle(notification.getTitle())
                        .setBody(notification.getMessage());
                String imageUrl = nonEmpty(notification.getImageUrl());
                if (imageUrl != null && imageUrl.startsWith("http")) {
                    notifBuilder.setImage(imageUrl);
                }
                builder.setNotification(notifBuilder.build());
            }

            builder.addAllTokens(deviceTokens);

            var response =
                    firebaseMessaging.sendEachForMulticast(builder.build());

            log.info(
                    "Multicast notification sent successfully. " +
                    "Success={}, Failure={}",
                    response.getSuccessCount(),
                    response.getFailureCount()
            );

            List<SendResponse> responses =
                    response.getResponses();

            for (int i = 0; i < responses.size(); i++) {

                SendResponse sendResponse =
                        responses.get(i);

                if (!sendResponse.isSuccessful()) {

                    String failedToken =
                            deviceTokens.get(i);

                    log.warn(
                            "Failed notification delivery. Token={}",
                            failedToken
                    );

                    deviceTokenService
                            .deactivateDeviceTokenByString(
                                    failedToken
                            );
                }
            }

        } catch (Exception e) {

            log.error(
                    "Error sending multicast notification",
                    e
            );
        }
    }

    private Map<String, String> buildDataPayload(NotificationResponse notification) {
        Map<String, String> data = new HashMap<>();
        String title = notification.getTitle() != null ? notification.getTitle() : "";
        String body = notification.getMessage() != null ? notification.getMessage() : "";
        String imageUrl = nonEmpty(notification.getImageUrl());
        String metadataJson = notification.getMetadataJson() != null ? notification.getMetadataJson() : "{}";

        String largeIcon = null;
        String bigPicture = imageUrl;
        String subType = "";

        try {
            if (!metadataJson.isBlank()) {
                JsonNode meta = OBJECT_MAPPER.readTree(metadataJson);
                if (meta != null && meta.isObject()) {
                    subType = firstText(meta, "eventType", "subType");
                    largeIcon = nonEmpty(firstText(meta, "shopLogo", "businessLogo", "logoUrl", "senderLogo", "avatarUrl"));
                    String metaBanner = nonEmpty(firstText(meta, "bannerUrl", "businessBanner", "shopBanner"));
                    if (bigPicture == null) {
                        bigPicture = metaBanner;
                    }
                    if (largeIcon == null && imageUrl != null) {
                        largeIcon = imageUrl;
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Could not parse metadataJson for FCM enrichment: {}", e.getMessage());
        }

        data.put("title", title);
        data.put("body", body);
        data.put("message", body);
        data.put("notificationId", notification.getNotificationId() != null ? notification.getNotificationId() : "");
        data.put("imageUrl", imageUrl != null ? imageUrl : "");
        data.put("largeIcon", largeIcon != null ? largeIcon : "");
        data.put("bigPicture", bigPicture != null ? bigPicture : "");
        data.put("targetId", notification.getTargetId() != null ? notification.getTargetId() : "");
        data.put("targetType", notification.getTargetType() != null ? notification.getTargetType() : "");
        data.put("type", notification.getType() != null ? notification.getType().name() : "SYSTEM");
        data.put("subType", subType);
        data.put("metadataJson", metadataJson);
        data.put("actionsJson", notification.getActionsJson() != null ? notification.getActionsJson() : "[]");
        data.put("deepLink", notification.getDeepLink() != null ? notification.getDeepLink() : "");
        return data;
    }

    private String firstText(JsonNode node, String... keys) {
        for (String key : keys) {
            if (node.has(key) && !node.get(key).isNull()) {
                String val = node.get(key).asText("");
                if (!val.isBlank() && !"null".equalsIgnoreCase(val)) {
                    return val.trim();
                }
            }
        }
        return "";
    }

    private String nonEmpty(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed)) return null;
        return trimmed;
    }

    @Override
    public CompletableFuture<Boolean> sendNotificationWithRetry(
            String userId,
            NotificationResponse notification,
            int maxRetries) {

        return CompletableFuture.supplyAsync(() -> {

            for (int i = 0; i < maxRetries; i++) {

                try {

                    var result =
                            sendPushNotificationToUser(
                                    userId,
                                    notification
                            ).get();

                    if (result) {
                        return true;
                    }

                } catch (Exception e) {

                    log.warn(
                            "Retry attempt {} failed for user: {}",
                            i + 1,
                            userId,
                            e
                    );

                    if (i < maxRetries - 1) {

                        try {

                            Thread.sleep(
                                    1000L * (long) Math.pow(2, i)
                            );

                        } catch (InterruptedException ex) {

                            Thread.currentThread().interrupt();
                        }
                    }
                }
            }

            log.error(
                    "Failed to send notification to user: {} " +
                    "after {} retries",
                    userId,
                    maxRetries
            );

            return false;
        });
    }
}
