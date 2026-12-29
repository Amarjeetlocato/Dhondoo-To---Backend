package com.whoami.launch.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.locato.constants.events.business.BusinessCreatedEvent;
import com.locato.constants.events.business.BusinessUpdatedEvent;
import com.whoami.launch.entities.Business;
import com.whoami.launch.repositories.BusinessRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class BusinessEventConsumer {

    private final BusinessRepository businessRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_BUSINESS_EVENTS:business-events}",
            groupId = "servicechat-business-group"
    )
    public void consumeBusinessEvent(ConsumerRecord<String, Object> record) {
        try {
            Object event = record.value();
            String rawBusinessId = null;
            String rawBusinessName = null;
            String rawLogoUrl = null;
            String rawBannerUrl = null;

            if (event instanceof Map<?, ?> map) {
                String eventType = String.valueOf(map.get("eventType"));
                if (eventType.contains("CREATED") || eventType.contains("UPDATED")) {
                    rawBusinessId = (String) map.get("businessId");
                    rawBusinessName = (String) map.get("businessName");
                    rawLogoUrl = (String) map.get("logoUrl");
                    rawBannerUrl = (String) map.get("bannerUrl");
                }
            } else if (event instanceof BusinessCreatedEvent b) {
                rawBusinessId = b.getBusinessId();
                rawBusinessName = b.getBusinessName();
                rawLogoUrl = b.getLogoUrl();
                rawBannerUrl = b.getBannerUrl();
            } else if (event instanceof BusinessUpdatedEvent b) {
                rawBusinessId = b.getBusinessId();
                rawBusinessName = b.getBusinessName();
                rawLogoUrl = b.getLogoUrl();
                rawBannerUrl = b.getBannerUrl();
            }

            final String businessId = rawBusinessId;
            final String businessName = rawBusinessName;
            final String imageUrl = (rawLogoUrl != null && !rawLogoUrl.isBlank()) ? rawLogoUrl : rawBannerUrl;

            if (businessId != null && !businessId.isBlank()) {
                Business biz = businessRepository.findByBusinessId(businessId)
                        .orElseGet(() -> {
                            Business b = new Business();
                            b.setBusinessId(businessId);
                            return b;
                        });

                if (businessName != null) {
                    biz.setBusinessName(businessName);
                }
                if (imageUrl != null) {
                    biz.setImageUrl(imageUrl);
                }

                businessRepository.save(biz);
                log.info("Servicechat synced business profile via Kafka event: businessId={}, imageUrl={}", businessId, imageUrl);
            }
        } catch (Exception e) {
            log.error("Error processing business event in Servicechat: {}", e.getMessage(), e);
        }
    }
}
