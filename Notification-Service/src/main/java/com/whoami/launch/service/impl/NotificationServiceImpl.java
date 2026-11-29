package com.whoami.launch.service.impl;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.locato.constants.events.business.BusinessCreatedEvent;
import com.locato.constants.events.business.BusinessDeletedEvent;
import com.locato.constants.events.business.BusinessStatusChangedEvent;
import com.locato.constants.events.business.BusinessUpdatedEvent;
import com.locato.constants.events.businessoperation.DocumentApprovedEvent;
import com.locato.constants.events.businessoperation.DocumentRejectedEvent;
import com.locato.constants.events.businessoperation.VerificationApprovedEvent;
import com.locato.constants.events.businessoperation.VerificationRejectedEvent;
import com.locato.constants.events.businessoperation.VerificationReuploadRequiredEvent;
import com.locato.constants.events.order.OrderEventType;
import com.locato.constants.events.order.OrderStatusEvent;
import com.locato.constants.events.product.ProductCreatedEvent;
import com.locato.constants.events.product.ProductDeletedEvent;
import com.locato.constants.events.product.ProductUpdatedEvent;
import com.locato.constants.events.reel.ReelCreatedEvent;
import com.locato.constants.events.reel.ReelDeletedEvent;
import com.locato.constants.events.reel.ReelUpdatedEvent;
import com.locato.constants.events.service.ServiceCreatedEvent;
import com.locato.constants.events.service.ServiceDeletedEvent;
import com.locato.constants.events.service.ServiceUpdatedEvent;
import com.whoami.launch.dto.NotificationRequest;
import com.whoami.launch.dto.NotificationResponse;
import com.whoami.launch.dto.UnreadCountResponse;
import com.whoami.launch.entity.Notification;
import com.whoami.launch.enums.NotificationType;
import com.whoami.launch.repository.NotificationRepository;
import com.whoami.launch.service.FCMService;
import com.whoami.launch.service.NotificationService;
import com.whoami.launch.service.NotificationTemplateService;

import lombok.extern.slf4j.Slf4j;

/**
 * Service for managing notifications.
 */
@Slf4j
@Service
public class NotificationServiceImpl
        implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final Optional<FCMService> fcmService;
    private final NotificationTemplateService templateService;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            Optional<FCMService> fcmService,
            NotificationTemplateService templateService) {

        this.notificationRepository = notificationRepository;
        this.fcmService = fcmService;
        this.templateService = templateService;
    }

    @Override
    @Transactional
    public NotificationResponse createNotification(
            NotificationRequest request) {

        log.info(
                "Creating notification for user: {}",
                request.getUserId()
        );

        String notificationId =
                "NOTIF_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

        String actionsJson =
                request.getActionsJson() != null && !request.getActionsJson().isBlank()
                        ? request.getActionsJson()
                        : templateService.buildActions(request.getType());

        String deepLink =
                request.getDeepLink() != null && !request.getDeepLink().isBlank()
                        ? request.getDeepLink()
                        : templateService.buildDeepLink(request.getType(), request.getTargetId());

        Notification notification =
                Notification.builder()
                        .notificationId(notificationId)
                        .userId(request.getUserId())
                        .title(request.getTitle())
                        .message(request.getMessage())
                        .imageUrl(request.getImageUrl())
                        .targetId(request.getTargetId())
                        .targetType(request.getTargetType())
                        .actionsJson(actionsJson)
                        .deepLink(deepLink)
                        .metadataJson(
                                request.getMetadataJson() != null
                                        ? request.getMetadataJson()
                                        : "{}"
                        )
                        .type(request.getType())
                        .isRead(false)
                        .isDeleted(false)
                        .build();

        Notification savedNotification =
                notificationRepository.save(notification);

        log.info(
                "Notification created successfully with ID: {}",
                notificationId
        );

        NotificationResponse response =
                mapToResponse(savedNotification);

        if (Boolean.TRUE.equals(request.getSendPush())) {

            if (fcmService.isPresent()) {

                fcmService.get()
                        .sendNotificationWithRetry(
                                request.getUserId(),
                                response,
                                3
                        );

            } else {

                log.warn(
                        "FCM service not available, skipping push notification for user: {}",
                        request.getUserId()
                );
            }
        }

        return response;
    }

    @Override
    public Page<NotificationResponse> getNotifications(
            String userId,
            Pageable pageable) {

        log.info(
                "Fetching notifications for user: {} with pagination",
                userId
        );

        return notificationRepository
                .findByUserIdAndIsDeletedFalseOrderByCreatedAtDesc(
                        userId,
                        pageable
                )
                .map(this::mapToResponse);
    }

    @Override
    public Page<NotificationResponse> getUnreadNotifications(
            String userId,
            Pageable pageable) {

        log.info(
                "Fetching unread notifications for user: {}",
                userId
        );

        return notificationRepository
                .findByUserIdAndIsReadFalseAndIsDeletedFalseOrderByCreatedAtDesc(
                        userId,
                        pageable
                )
                .map(this::mapToResponse);
    }

    @Override
    public Page<NotificationResponse> getNotificationsByType(
            String userId,
            String type,
            Pageable pageable) {

        log.info(
                "Fetching notifications for user: {} with type: {}",
                userId,
                type
        );

        NotificationType notificationType =
                Enum.valueOf(
                        NotificationType.class,
                        type.toUpperCase()
                );

        return notificationRepository
                .findByUserIdAndTypeAndIsDeletedFalseOrderByCreatedAtDesc(
                        userId,
                        notificationType,
                        pageable
                )
                .map(this::mapToResponse);
    }

    @Override
    public UnreadCountResponse getUnreadCount(
            String userId) {

        log.info(
                "Fetching unread count for user: {}",
                userId
        );

        Long unreadCount =
                notificationRepository
                        .countUnreadNotifications(userId);

        Long totalCount =
                notificationRepository
                        .countTotalNotifications(userId);

        return UnreadCountResponse.builder()
                .userId(userId)
                .unreadCount(unreadCount)
                .totalCount(totalCount)
                .build();
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(
            String notificationId) {

        log.info(
                "Marking notification as read: {}",
                notificationId
        );

        Notification notification =
                notificationRepository
                        .findByNotificationId(notificationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Notification not found: "
                                                + notificationId
                                )
                        );

        notificationRepository.markAsRead(notificationId);

        notification.setIsRead(true);

        return mapToResponse(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(String userId) {

        log.info(
                "Marking all notifications as read for user: {}",
                userId
        );

        notificationRepository.markAllAsRead(userId);
    }

    @Override
    @Transactional
    public void deleteNotification(
            String notificationId) {

        log.info(
                "Deleting notification: {}",
                notificationId
        );

        notificationRepository
                .findByNotificationId(notificationId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Notification not found: "
                                        + notificationId
                        )
                );

        notificationRepository
                .softDeleteById(notificationId);
    }

    @Override
    public NotificationResponse getNotificationById(
            String notificationId) {

        log.info(
                "Fetching notification: {}",
                notificationId
        );

        Notification notification =
                notificationRepository
                        .findByNotificationId(notificationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Notification not found: "
                                                + notificationId
                                )
                        );

        return mapToResponse(notification);
    }

    @Override
    public boolean hasUnreadNotifications(
            String userId) {

        return notificationRepository
                .hasUnreadNotifications(userId);
    }

    private NotificationResponse mapToResponse(
            Notification notification) {

        return NotificationResponse.builder()
                .notificationId(notification.getNotificationId())
                .userId(notification.getUserId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .imageUrl(notification.getImageUrl())
                .targetId(notification.getTargetId())
                .targetType(notification.getTargetType())
                .type(notification.getType())
                .isRead(notification.getIsRead())
                .metadataJson(notification.getMetadataJson())
                .actionsJson(notification.getActionsJson())
                .deepLink(notification.getDeepLink())
                .isDeleted(notification.getIsDeleted())
                .createdAt(notification.getCreatedAt())
                .updatedAt(notification.getUpdatedAt())
                .build();
    }

    @Override
    public void handleBusinessCreated(
            BusinessCreatedEvent event) {

        String metadataJson = """
                {
                  "businessName":"%s",
                  "logoUrl":"%s",
                  "bannerUrl":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getBusinessName()),
                escapeJson(event.getLogoUrl()),
                escapeJson(event.getBannerUrl()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Business Created")
                        .message(
                                "Your business '"
                                        + event.getBusinessName()
                                        + "' has been created successfully."
                        )
                        .targetId(event.getBusinessId())
                        .targetType("BUSINESS")
                        .imageUrl(event.getLogoUrl())
                        .metadataJson(metadataJson)
                        .type(NotificationType.SHOP)
                        .deepLink("/shop/" + event.getBusinessId())
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleBusinessUpdated(
            BusinessUpdatedEvent event) {

        String metadataJson = """
                {
                  "businessName":"%s",
                  "logoUrl":"%s",
                  "bannerUrl":"%s",
                  "changes":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getBusinessName()),
                escapeJson(event.getLogoUrl()),
                escapeJson(event.getBannerUrl()),
                escapeJson(event.getChanges() != null ? event.getChanges().toString() : ""),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Business Updated")
                        .message(
                                "Your business '"
                                        + event.getBusinessName()
                                        + "' has been updated."
                        )
                        .targetId(event.getBusinessId())
                        .targetType("BUSINESS")
                        .imageUrl(event.getLogoUrl())
                        .metadataJson(metadataJson)
                        .type(NotificationType.SHOP)
                        .deepLink("/shop/" + event.getBusinessId())
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleBusinessStatusChanged(
            BusinessStatusChangedEvent event) {

        String metadataJson = """
                {
                  "businessName":"%s",
                  "previousStatus":"%s",
                  "businessStatus":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getBusinessName()),
                escapeJson(event.getPreviousStatus() != null ? event.getPreviousStatus().toString() : ""),
                escapeJson(event.getBusinessStatus() != null ? event.getBusinessStatus().toString() : ""),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Business Status Updated")
                        .message(
                                "Your business '"
                                        + event.getBusinessName()
                                        + "' status changed from "
                                        + event.getPreviousStatus()
                                        + " to "
                                        + event.getBusinessStatus()
                                        + "."
                        )
                        .targetId(event.getBusinessId())
                        .targetType("BUSINESS")
                        .imageUrl(event.getLogoUrl())
                        .metadataJson(metadataJson)
                        .type(NotificationType.SHOP)
                        .deepLink("/shop/" + event.getBusinessId())
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleBusinessDeleted(
            BusinessDeletedEvent event) {

        String metadataJson = """
                {
                  "businessName":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getBusinessName()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Business Deleted")
                        .message(
                                "Your business '"
                                        + event.getBusinessName()
                                        + "' has been deleted."
                        )
                        .targetId(event.getBusinessId())
                        .targetType("BUSINESS")
                        .imageUrl(event.getLogoUrl())
                        .metadataJson(metadataJson)
                        .type(NotificationType.SHOP)
                        .deepLink("/account")
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleProductCreated(
            ProductCreatedEvent event) {

        String imageUrl = null;

        if (event.getProductImages() != null
                && !event.getProductImages().isEmpty()) {

            imageUrl = event.getProductImages().get(0);
        }

        String metadataJson = """
                {
                  "productName":"%s",
                  "productPrice":"%s",
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getProductName()),
                escapeJson(event.getProductPrice() != null ? event.getProductPrice().toString() : ""),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Product Created")
                        .message(
                                "Your product '"
                                        + event.getProductName()
                                        + "' has been created successfully."
                        )
                        .targetId(event.getProductId())
                        .targetType("PRODUCT")
                        .imageUrl(imageUrl)
                        .metadataJson(metadataJson)
                        .type(NotificationType.PRODUCT)
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    
    @Override
    public void handleProductUpdated(
            ProductUpdatedEvent event) {

        String imageUrl = null;

        if (event.getProductImages() != null
                && !event.getProductImages().isEmpty()) {

            imageUrl = event.getProductImages().get(0);
        }

        String metadataJson = """
                {
                  "productName":"%s",
                  "productPrice":"%s",
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "changes":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getProductName()),
                escapeJson(event.getProductPrice() != null ? event.getProductPrice().toString() : ""),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getChanges() != null ? event.getChanges().toString() : ""),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Product Updated")
                        .message(
                                "Your product '"
                                        + event.getProductName()
                                        + "' has been updated."
                        )
                        .targetId(event.getProductId())
                        .targetType("PRODUCT")
                        .imageUrl(imageUrl)
                        .metadataJson(metadataJson)
                        .type(NotificationType.PRODUCT)
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleProductDeleted(
            ProductDeletedEvent event) {

        String imageUrl = null;

        if (event.getProductImages() != null
                && !event.getProductImages().isEmpty()) {

            imageUrl = event.getProductImages().get(0);
        }

        String metadataJson = """
                {
                  "productName":"%s",
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getProductName()),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Product Deleted")
                        .message(
                                "Your product '"
                                        + event.getProductName()
                                        + "' has been deleted."
                        )
                        .targetId(event.getProductId())
                        .targetType("PRODUCT")
                        .imageUrl(imageUrl)
                        .metadataJson(metadataJson)
                        .type(NotificationType.PRODUCT)
                        .deepLink("/account")
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleServiceCreated(
            ServiceCreatedEvent event) {

        String metadataJson = """
                {
                  "serviceDescription":"%s",
                  "price":"%s",
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getServiceDescription()),
                escapeJson(event.getPrice() != null ? event.getPrice().toString() : ""),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Service Created")
                        .message(
                                "Your service '"
                                        + event.getServiceName()
                                        + "' has been created successfully."
                        )
                        .targetId(event.getServiceId())
                        .targetType("SERVICE")
                        .imageUrl(event.getServiceThumbnail())
                        .metadataJson(metadataJson)
                        .type(NotificationType.SERVICE)
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleServiceUpdated(
            ServiceUpdatedEvent event) {

        String metadataJson = """
                {
                  "serviceDescription":"%s",
                  "price":"%s",
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "changes":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getServiceDescription()),
                escapeJson(event.getPrice() != null ? event.getPrice().toString() : ""),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getChanges() != null ? event.getChanges().toString() : ""),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Service Updated")
                        .message(
                                "Your service '"
                                        + event.getServiceName()
                                        + "' has been updated."
                        )
                        .targetId(event.getServiceId())
                        .targetType("SERVICE")
                        .imageUrl(event.getServiceThumbnail())
                        .metadataJson(metadataJson)
                        .type(NotificationType.SERVICE)
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleServiceDeleted(
            ServiceDeletedEvent event) {

        String metadataJson = """
                {
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Service Deleted")
                        .message(
                                "Your service '"
                                        + event.getServiceName()
                                        + "' has been deleted."
                        )
                        .targetId(event.getServiceId())
                        .targetType("SERVICE")
                        .imageUrl(event.getServiceThumbnail())
                        .metadataJson(metadataJson)
                        .type(NotificationType.SERVICE)
                        .deepLink("/account")
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    

    @Override
    public void handleReelCreated(
            ReelCreatedEvent event) {

        String metadataJson = """
                {
                  "reelVideo":"%s",
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getReelVideo()),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Reel Created")
                        .message(
                                "Your reel for '"
                                        + event.getBusinessName()
                                        + "' has been created successfully."
                        )
                        .targetId(event.getReelId())
                        .targetType("REEL")
                        .imageUrl(event.getReelThumbnail())
                        .metadataJson(metadataJson)
                        .type(NotificationType.REEL)
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    @Override
    public void handleReelUpdated(
            ReelUpdatedEvent event) {

        String metadataJson = """
                {
                  "reelVideo":"%s",
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "changes":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getReelVideo()),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getChanges() != null ? event.getChanges().toString() : ""),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Reel Updated")
                        .message(
                                "Your reel for '"
                                        + event.getBusinessName()
                                        + "' has been updated."
                        )
                        .targetId(event.getReelId())
                        .targetType("REEL")
                        .imageUrl(event.getReelThumbnail())
                        .metadataJson(metadataJson)
                        .type(NotificationType.REEL)
                        .sendPush(true)
                        .build();

        createNotification(request);
    }
    
    
    @Override
    public void handleReelDeleted(
            ReelDeletedEvent event) {

        String metadataJson = """
                {
                  "businessName":"%s",
                  "businessLogo":"%s",
                  "businessBanner":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getBusinessBanner()),
                escapeJson(event.getEventType() != null ? event.getEventType().toString() : ""),
                escapeJson(event.getEventId() != null ? event.getEventId().toString() : "")
        );

        NotificationRequest request =
                NotificationRequest.builder()
                        .userId(event.getUserId())
                        .title("Reel Deleted")
                        .message(
                                "Your reel for '"
                                        + event.getBusinessName()
                                        + "' has been deleted."
                        )
                        .targetId(event.getReelId())
                        .targetType("REEL")
                        .imageUrl(event.getReelThumbnail())
                        .metadataJson(metadataJson)
                        .type(NotificationType.REEL)
                        .deepLink("/account")
                        .sendPush(true)
                        .build();

        createNotification(request);
    }

    @Override
    public void handleDocumentApproved(DocumentApprovedEvent event) {
        String userId = event.getPerformedBy() != null && !event.getPerformedBy().isEmpty() 
            ? event.getPerformedBy() : "USER_" + event.getBusinessId();

        NotificationRequest request = NotificationRequest.builder()
                .userId(userId)
                .title("Business Document Approved ✔️")
                .message("Your business document has been approved by admin! Step 3 (Verification Video) is now unlocked.")
                .targetId(event.getBusinessId())
                .targetType("BUSINESS_VERIFICATION")
                .type(NotificationType.SHOP)
                .metadataJson("{\"eventType\":\"BUSINESS_VERIFICATION\",\"businessId\":\"" + escapeJson(event.getBusinessId()) + "\"}")
                .deepLink("/account/verification-dashboard?businessId=" + event.getBusinessId())
                .sendPush(true)
                .build();

        createNotification(request);
    }

    @Override
    public void handleDocumentRejected(DocumentRejectedEvent event) {
        String userId = event.getPerformedBy() != null && !event.getPerformedBy().isEmpty() 
            ? event.getPerformedBy() : "USER_" + event.getBusinessId();

        NotificationRequest request = NotificationRequest.builder()
                .userId(userId)
                .title("Document Verification Status Update ⚠️")
                .message("Your business document requires review: " + (event.getReason() != null ? event.getReason() : "Please re-upload document."))
                .targetId(event.getBusinessId())
                .targetType("BUSINESS_VERIFICATION")
                .type(NotificationType.SHOP)
                .metadataJson("{\"eventType\":\"BUSINESS_VERIFICATION\",\"businessId\":\"" + escapeJson(event.getBusinessId()) + "\"}")
                .deepLink("/account/verification-dashboard?businessId=" + event.getBusinessId())
                .sendPush(true)
                .build();

        createNotification(request);
    }

    @Override
    public void handleVerificationApproved(VerificationApprovedEvent event) {
        String userId = event.getPerformedBy() != null && !event.getPerformedBy().isEmpty() 
            ? event.getPerformedBy() : "USER_" + event.getBusinessId();

        NotificationRequest request = NotificationRequest.builder()
                .userId(userId)
                .title("Business Verification Approved 🎉")
                .message("Congratulations! Your business verification has been approved by admin. Your official verified merchant badge is active.")
                .targetId(event.getBusinessId())
                .targetType("BUSINESS_VERIFICATION")
                .type(NotificationType.SHOP)
                .metadataJson("{\"eventType\":\"BUSINESS_VERIFICATION\",\"businessId\":\"" + escapeJson(event.getBusinessId()) + "\"}")
                .deepLink("/account/verification-dashboard?businessId=" + event.getBusinessId())
                .sendPush(true)
                .build();

        createNotification(request);
    }

    @Override
    public void handleVerificationRejected(VerificationRejectedEvent event) {
        String userId = event.getPerformedBy() != null && !event.getPerformedBy().isEmpty() 
            ? event.getPerformedBy() : "USER_" + event.getBusinessId();

        NotificationRequest request = NotificationRequest.builder()
                .userId(userId)
                .title("Business Verification Status Update ⚠️")
                .message("Your business verification request was reviewed: " + (event.getReason() != null ? event.getReason() : "Please review feedback."))
                .targetId(event.getBusinessId())
                .targetType("BUSINESS_VERIFICATION")
                .type(NotificationType.SHOP)
                .metadataJson("{\"eventType\":\"BUSINESS_VERIFICATION\",\"businessId\":\"" + escapeJson(event.getBusinessId()) + "\"}")
                .deepLink("/account/verification-dashboard?businessId=" + event.getBusinessId())
                .sendPush(true)
                .build();

        createNotification(request);
    }

    @Override
    public void handleVerificationReuploadRequired(VerificationReuploadRequiredEvent event) {
        String userId = event.getPerformedBy() != null && !event.getPerformedBy().isEmpty() 
            ? event.getPerformedBy() : "USER_" + event.getBusinessId();

        NotificationRequest request = NotificationRequest.builder()
                .userId(userId)
                .title("Video Re-upload Required 📹")
                .message("Reviewer feedback: " + (event.getReason() != null ? event.getReason() : "Please record and submit a new verification video."))
                .targetId(event.getBusinessId())
                .targetType("BUSINESS_VERIFICATION")
                .type(NotificationType.SHOP)
                .metadataJson("{\"eventType\":\"BUSINESS_VERIFICATION\",\"businessId\":\"" + escapeJson(event.getBusinessId()) + "\"}")
                .deepLink("/account/verification-dashboard?businessId=" + event.getBusinessId())
                .sendPush(true)
                .build();

        createNotification(request);
    }

    @Override
    public void handleOrderStatusEvent(OrderStatusEvent event) {
        if (event == null || event.getOrderId() == null) {
            return;
        }

        OrderEventType eventType = event.getEventType();
        if (eventType == null) {
            eventType = mapOrderStatusStringToEventType(event.getCurrentStatus());
        }
        if (eventType == null) {
            return;
        }

        String orderId = event.getOrderId();
        String shortId = (event.getShortOrderId() != null && !event.getShortOrderId().isBlank())
                ? event.getShortOrderId()
                : (orderId.length() > 6 ? orderId.substring(orderId.length() - 6).toUpperCase() : orderId.toUpperCase());
        String shopName = (event.getBusinessName() != null && !event.getBusinessName().isBlank())
                ? event.getBusinessName()
                : "Shop";
        String itemsSummary = (event.getItemsSummary() != null && !event.getItemsSummary().isBlank())
                ? event.getItemsSummary()
                : "Order items";
        String totalStr = event.getTotalAmount() != null
                ? event.getTotalAmount().stripTrailingZeros().toPlainString()
                : (event.getSubtotal() != null ? event.getSubtotal().stripTrailingZeros().toPlainString() : "0");
        String deliveryFeeStr = event.getDeliveryFee() != null
                ? event.getDeliveryFee().stripTrailingZeros().toPlainString()
                : "0";
        String fulfillment = event.getFulfillmentType() != null ? event.getFulfillmentType().toUpperCase() : "HOME_DELIVERY";
        boolean isSelfPickup = "SELF_PICKUP".equals(fulfillment)
                || "PICKUP".equals(fulfillment)
                || "STORE_PICKUP".equals(fulfillment);
        String fulfillmentLabel = isSelfPickup ? "Self Pickup" : "Home Delivery";

        String customerTitle;
        String customerMessage;
        String shopkeeperTitle;
        String shopkeeperMessage;

        switch (eventType) {
            case ORDER_CREATED -> {
                customerTitle = "Order Placed 🛒";
                customerMessage = "Your " + fulfillmentLabel + " order #" + shortId + " at " + shopName
                        + " (₹" + totalStr + ") has been placed. Waiting for shopkeeper confirmation.";
                shopkeeperTitle = "New Order Received 🔔";
                shopkeeperMessage = "New " + fulfillmentLabel + " order #" + shortId + " (" + itemsSummary
                        + ", ₹" + totalStr + "). Tap to accept or reject!";
            }
            case ORDER_ACCEPTED -> {
                customerTitle = "Order Accepted ✅";
                customerMessage = isSelfPickup
                        ? shopName + " accepted your pickup order #" + shortId + " (Total: ₹" + totalStr + ")."
                        : shopName + " accepted your order #" + shortId + ". Delivery charges will be confirmed before payment.";
                shopkeeperTitle = "Order #" + shortId + " Accepted";
                shopkeeperMessage = isSelfPickup
                        ? "You accepted pickup order #" + shortId + ". Confirm payment and start preparing."
                        : "You accepted order #" + shortId + ". Add delivery charges in receipt if needed and confirm payment.";
            }
            case ORDER_DETAILS_UPDATED -> {
                customerTitle = "Order Bill Updated 🧾";
                customerMessage = shopName + " updated order #" + shortId + " (Delivery Fee: ₹" + deliveryFeeStr
                        + ", Grand Total: ₹" + totalStr + "). Please review and confirm before payment.";
                shopkeeperTitle = "Order #" + shortId + " Bill Updated";
                shopkeeperMessage = "Updated receipt for order #" + shortId + " (Delivery Fee: ₹" + deliveryFeeStr
                        + ", Grand Total: ₹" + totalStr + ") sent to customer.";
            }
            case ORDER_PAYMENT_CONFIRMED -> {
                customerTitle = "Payment Confirmed 💳";
                customerMessage = "Your payment of ₹" + totalStr + " is confirmed by " + shopName
                        + " for order #" + shortId + ". Preparing your order next!";
                shopkeeperTitle = "Payment Confirmed (#" + shortId + ") 💰";
                shopkeeperMessage = "Payment confirmed for order #" + shortId + " (₹" + totalStr
                        + "). Proceed to prepare the items!";
            }
            case ORDER_PREPARING -> {
                customerTitle = "Order Preparing 👨‍🍳";
                customerMessage = shopName + " is now preparing your order #" + shortId + ".";
                shopkeeperTitle = "Preparing Order #" + shortId;
                shopkeeperMessage = "Order #" + shortId + " is marked as Preparing. Mark Ready once packed.";
            }
            case ORDER_READY -> {
                if (isSelfPickup) {
                    customerTitle = "Ready for Pickup 🛍️";
                    customerMessage = "Your order #" + shortId + " is ready at " + shopName + "! You can pick it up now.";
                    shopkeeperTitle = "Order #" + shortId + " Ready for Pickup 📦";
                    shopkeeperMessage = "Order #" + shortId + " is ready for customer pickup. Mark Handed Over once collected.";
                } else {
                    customerTitle = "Order Packed & Ready 📦";
                    customerMessage = "Your order #" + shortId + " is packed and ready for dispatch from " + shopName + ".";
                    shopkeeperTitle = "Order #" + shortId + " Ready for Dispatch 📦";
                    shopkeeperMessage = "Order #" + shortId + " is packed and ready. Dispatch or assign courier now!";
                }
            }
            case ORDER_DISPATCHED -> {
                String partnerSuffix = (event.getDeliveryPartner() != null && !event.getDeliveryPartner().isBlank())
                        ? " via " + event.getDeliveryPartner() : "";
                String trackingSuffix = (event.getTrackingId() != null && !event.getTrackingId().isBlank())
                        ? " (Tracking: " + event.getTrackingId() + ")" : "";
                customerTitle = "Order Dispatched 🛵";
                customerMessage = "Your order #" + shortId + " from " + shopName + " has been dispatched"
                        + partnerSuffix + trackingSuffix + ".";
                shopkeeperTitle = "Order #" + shortId + " Dispatched 🛵";
                shopkeeperMessage = "Order #" + shortId + " has been dispatched" + partnerSuffix + trackingSuffix + ".";
            }
            case ORDER_OUT_FOR_DELIVERY -> {
                String partner = (event.getDeliveryPartner() != null && !event.getDeliveryPartner().isBlank())
                        ? event.getDeliveryPartner() : "delivery partner";
                String trackingInfo = (event.getTrackingId() != null && !event.getTrackingId().isBlank())
                        ? " • Tracking: " + event.getTrackingId() : "";
                String etaInfo = (event.getEstimatedDeliveryTime() != null && !event.getEstimatedDeliveryTime().isBlank())
                        ? " • ETA: " + event.getEstimatedDeliveryTime() : "";
                customerTitle = "Out for Delivery 🛵";
                customerMessage = "Your order #" + shortId + " from " + shopName + " is on the way via "
                        + partner + trackingInfo + etaInfo + ".";
                shopkeeperTitle = "Order #" + shortId + " Out for Delivery 🛵";
                shopkeeperMessage = "Order #" + shortId + " is out for delivery via " + partner + trackingInfo + ".";
            }
            case ORDER_DELIVERED -> {
                customerTitle = "Order Delivered 🎉";
                customerMessage = "Your order #" + shortId + " from " + shopName
                        + " has been delivered successfully. Thank you for shopping!";
                shopkeeperTitle = "Order #" + shortId + " Delivered ✅";
                shopkeeperMessage = "Order #" + shortId + " (₹" + totalStr + ") has been delivered successfully!";
            }
            case ORDER_REJECTED -> {
                customerTitle = "Order Rejected ❌";
                customerMessage = "Sorry, " + shopName + " could not accept your order #" + shortId + ".";
                shopkeeperTitle = "Order #" + shortId + " Rejected";
                shopkeeperMessage = "You rejected order #" + shortId + ".";
            }
            case ORDER_CANCELLED -> {
                customerTitle = "Order Cancelled ❌";
                customerMessage = "Order #" + shortId + " with " + shopName + " has been cancelled.";
                shopkeeperTitle = "Order #" + shortId + " Cancelled ❌";
                shopkeeperMessage = "Order #" + shortId + " (" + itemsSummary + ") has been cancelled.";
            }
            default -> {
                return;
            }
        }

        if (event.getCustomerId() != null && !event.getCustomerId().isBlank()) {
            String customerMeta = buildOrderMetadataJson(event, eventType, "CUSTOMER");
            NotificationRequest customerReq = NotificationRequest.builder()
                    .userId(event.getCustomerId())
                    .title(customerTitle)
                    .message(customerMessage)
                    .imageUrl(event.getBusinessLogo())
                    .targetId(orderId)
                    .targetType("ORDER")
                    .type(NotificationType.ORDER)
                    .sendPush(true)
                    .metadataJson(customerMeta)
                    .deepLink("/orders/" + orderId + "?tab=buying")
                    .build();
            createNotification(customerReq);
        }

        if (event.getBusinessOwnerId() != null && !event.getBusinessOwnerId().isBlank()) {
            String ownerMeta = buildOrderMetadataJson(event, eventType, "SHOPKEEPER");
            NotificationRequest ownerReq = NotificationRequest.builder()
                    .userId(event.getBusinessOwnerId())
                    .title(shopkeeperTitle)
                    .message(shopkeeperMessage)
                    .imageUrl(event.getBusinessLogo())
                    .targetId(orderId)
                    .targetType("ORDER")
                    .type(NotificationType.ORDER)
                    .sendPush(true)
                    .metadataJson(ownerMeta)
                    .deepLink("/orders/" + orderId + "?tab=selling")
                    .build();
            createNotification(ownerReq);
        } else {
            log.warn("Skipping shopkeeper notification for orderId={} because businessOwnerId is missing", orderId);
        }
    }

    private OrderEventType mapOrderStatusStringToEventType(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return switch (status.toUpperCase()) {
            case "REQUESTED" -> OrderEventType.ORDER_CREATED;
            case "ACCEPTED" -> OrderEventType.ORDER_ACCEPTED;
            case "PAYMENT_CONFIRMED" -> OrderEventType.ORDER_PAYMENT_CONFIRMED;
            case "PREPARING" -> OrderEventType.ORDER_PREPARING;
            case "READY" -> OrderEventType.ORDER_READY;
            case "DISPATCHED" -> OrderEventType.ORDER_DISPATCHED;
            case "OUT_FOR_DELIVERY" -> OrderEventType.ORDER_OUT_FOR_DELIVERY;
            case "DELIVERED" -> OrderEventType.ORDER_DELIVERED;
            case "REJECTED" -> OrderEventType.ORDER_REJECTED;
            case "CANCELLED" -> OrderEventType.ORDER_CANCELLED;
            default -> null;
        };
    }

    private String buildOrderMetadataJson(OrderStatusEvent event, OrderEventType eventType, String recipientRole) {
        return """
                {
                  "orderId":"%s",
                  "shortOrderId":"%s",
                  "businessId":"%s",
                  "shopId":"%s",
                  "shopName":"%s",
                  "shopLogo":"%s",
                  "previousStatus":"%s",
                  "currentStatus":"%s",
                  "fulfillmentType":"%s",
                  "deliveryFee":"%s",
                  "totalAmount":"%s",
                  "trackingId":"%s",
                  "deliveryPartner":"%s",
                  "recipientRole":"%s",
                  "eventType":"%s",
                  "eventId":"%s"
                }
                """.formatted(
                escapeJson(event.getOrderId()),
                escapeJson(event.getShortOrderId()),
                escapeJson(event.getBusinessId()),
                escapeJson(event.getBusinessId()),
                escapeJson(event.getBusinessName()),
                escapeJson(event.getBusinessLogo()),
                escapeJson(event.getPreviousStatus()),
                escapeJson(event.getCurrentStatus()),
                escapeJson(event.getFulfillmentType()),
                event.getDeliveryFee() != null ? event.getDeliveryFee().toPlainString() : "0",
                event.getTotalAmount() != null ? event.getTotalAmount().toPlainString() : "0",
                escapeJson(event.getTrackingId()),
                escapeJson(event.getDeliveryPartner()),
                escapeJson(recipientRole),
                eventType != null ? eventType.name() : "",
                event.getEventId() != null ? event.getEventId().toString() : ""
        );
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}