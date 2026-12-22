package com.whoami.launch.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.locato.constants.events.product.ProductCreatedEvent;
import com.locato.constants.events.product.ProductDeletedEvent;
import com.locato.constants.events.product.ProductUpdatedEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.launch.service.NotificationService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProductEventConsumer {

    private final NotificationService notificationService;


    @KafkaListener(
            topics = "${KAFKA_TOPIC_PRODUCT_EVENTS:product-events}",
            groupId = "notification-group"
    )
    public void consume(
            ConsumerRecord<String, Object> record
    ) {

        System.out.println("========== PRODUCT KAFKA RECEIVED ==========");

        Object event = record.value();

        System.out.println("Value Class = "
                + event.getClass().getName());

        System.out.println("Value = " + event);

        if (event instanceof ProductCreatedEvent e) {

            System.out.println("PRODUCT CREATED DETECTED");

            notificationService.handleProductCreated(e);
        }

        else if (event instanceof ProductUpdatedEvent e) {

            System.out.println("PRODUCT UPDATED DETECTED");

            notificationService.handleProductUpdated(e);
        }

        else if (event instanceof ProductDeletedEvent e) {

            System.out.println("PRODUCT DELETED DETECTED");

            notificationService.handleProductDeleted(e);
        }

        else if (event instanceof java.util.Map<?, ?> map) {
            String eventType = map.get("eventType") != null ? map.get("eventType").toString() : null;
            String userId = map.get("userId") != null ? map.get("userId").toString() : null;
            String productId = map.get("productId") != null ? map.get("productId").toString() : null;
            String productName = map.get("productName") != null ? map.get("productName").toString() : "Product";

            if (userId != null && productId != null) {
                if ("PRODUCT_DELETED".equals(eventType)) {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Product Deleted 🗑️")
                                    .message("Product '" + productName + "' was deleted.")
                                    .targetId(productId)
                                    .targetType("PRODUCT")
                                    .type(com.whoami.launch.enums.NotificationType.PRODUCT)
                                    .sendPush(true)
                                    .deepLink("/account")
                                    .build()
                    );
                } else if ("PRODUCT_UPDATED".equals(eventType)) {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Product Updated ✏️")
                                    .message("Product '" + productName + "' was updated successfully.")
                                    .targetId(productId)
                                    .targetType("PRODUCT")
                                    .type(com.whoami.launch.enums.NotificationType.PRODUCT)
                                    .sendPush(true)
                                    .deepLink("/product/" + productId)
                                    .build()
                    );
                } else {
                    notificationService.createNotification(
                            com.whoami.launch.dto.NotificationRequest.builder()
                                    .userId(userId)
                                    .title("Product Created 📦")
                                    .message("Your product '" + productName + "' has been created successfully.")
                                    .targetId(productId)
                                    .targetType("PRODUCT")
                                    .type(com.whoami.launch.enums.NotificationType.PRODUCT)
                                    .sendPush(true)
                                    .deepLink("/product/" + productId)
                                    .build()
                    );
                }
            }
        }
    }

}