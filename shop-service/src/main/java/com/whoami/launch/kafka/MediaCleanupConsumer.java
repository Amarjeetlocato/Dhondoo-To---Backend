package com.whoami.launch.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.locato.constants.events.business.BusinessDeletedEvent;
import com.locato.constants.events.product.ProductDeletedEvent;
import com.locato.constants.events.reel.ReelDeletedEvent;
import com.locato.constants.events.service.ServiceDeletedEvent;
import com.whoami.launch.service.MediaStorageService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class MediaCleanupConsumer {

    private final MediaStorageService mediaStorageService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = {
                    "${KAFKA_TOPIC_PRODUCT_EVENTS:product-events}",
                    "${KAFKA_TOPIC_SERVICE_EVENTS:service-events}",
                    "${KAFKA_TOPIC_REEL_EVENTS:reel-events}",
                    "${KAFKA_TOPIC_BUSINESS_EVENTS:business-events}"
            },
            groupId = "shop-media-cleanup-group"
    )
    public void consumeDeletionEvent(ConsumerRecord<String, Object> record) {
        try {
            Object event = record.value();
            if (event instanceof Map<?, ?> map) {
                String eventType = String.valueOf(map.get("eventType"));
                if (eventType.contains("PRODUCT_DELETED")) {
                    ProductDeletedEvent pEvent = objectMapper.convertValue(map, ProductDeletedEvent.class);
                    mediaStorageService.deleteMediaFiles(pEvent.getProductImages());
                    mediaStorageService.deleteMediaFile(pEvent.getBusinessLogo());
                    mediaStorageService.deleteMediaFile(pEvent.getBusinessBanner());
                } else if (eventType.contains("SERVICE_DELETED")) {
                    ServiceDeletedEvent sEvent = objectMapper.convertValue(map, ServiceDeletedEvent.class);
                    mediaStorageService.deleteMediaFile(sEvent.getServiceThumbnail());
                    mediaStorageService.deleteMediaFile(sEvent.getServiceVideo());
                    mediaStorageService.deleteMediaFile(sEvent.getBusinessLogo());
                    mediaStorageService.deleteMediaFile(sEvent.getBusinessBanner());
                } else if (eventType.contains("REEL_DELETED")) {
                    ReelDeletedEvent rEvent = objectMapper.convertValue(map, ReelDeletedEvent.class);
                    mediaStorageService.deleteMediaFile(rEvent.getReelThumbnail());
                    mediaStorageService.deleteMediaFile(rEvent.getReelVideo());
                    mediaStorageService.deleteMediaFile(rEvent.getBusinessLogo());
                    mediaStorageService.deleteMediaFile(rEvent.getBusinessBanner());
                } else if (eventType.contains("BUSINESS_DELETED")) {
                    BusinessDeletedEvent bEvent = objectMapper.convertValue(map, BusinessDeletedEvent.class);
                    mediaStorageService.deleteMediaFile(bEvent.getLogoUrl());
                    mediaStorageService.deleteMediaFile(bEvent.getBannerUrl());
                }
            } else if (event instanceof ProductDeletedEvent pEvent) {
                mediaStorageService.deleteMediaFiles(pEvent.getProductImages());
            } else if (event instanceof ServiceDeletedEvent sEvent) {
                mediaStorageService.deleteMediaFile(sEvent.getServiceThumbnail());
                mediaStorageService.deleteMediaFile(sEvent.getServiceVideo());
            } else if (event instanceof ReelDeletedEvent rEvent) {
                mediaStorageService.deleteMediaFile(rEvent.getReelThumbnail());
                mediaStorageService.deleteMediaFile(rEvent.getReelVideo());
            } else if (event instanceof BusinessDeletedEvent bEvent) {
                mediaStorageService.deleteMediaFile(bEvent.getLogoUrl());
                mediaStorageService.deleteMediaFile(bEvent.getBannerUrl());
            }
        } catch (Exception e) {
            log.error("Error processing media cleanup for Kafka record: {}", e.getMessage(), e);
        }
    }
}
