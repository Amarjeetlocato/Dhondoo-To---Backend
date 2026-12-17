package com.whoami.launch.consumer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.locato.constants.topics.KafkaTopics;
import com.locato.dto.BusinessResponseDTO;
import com.locato.dto.BusinessVerifiedEvent;
import com.locato.dto.ShopCreatedEvent;
import com.locato.dto.ShopStatusChangedEvent;
import com.locato.dto.ShopUpdatedEvent;
import com.locato.dto.UserCreatedEvent;
import com.whoami.launch.dto.UserResponseDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class SuperUserEventConsumer {

    // Thread-safe stores for domain events received via Kafka
    private static final Map<String, UserResponseDto> USER_STORE = new ConcurrentHashMap<>();
    private static final Map<String, com.whoami.launch.dto.BusinessResponseDTO> BUSINESS_STORE = new ConcurrentHashMap<>();

    public static List<UserResponseDto> getRecordedUsers() {
        return new ArrayList<>(USER_STORE.values());
    }

    public static List<com.whoami.launch.dto.BusinessResponseDTO> getRecordedBusinesses() {
        return new ArrayList<>(BUSINESS_STORE.values());
    }

    @KafkaListener(
            topics = {KafkaTopics.SHOP_EVENTS, KafkaTopics.BUSINESS_EVENTS, KafkaTopics.USER_EVENTS},
            groupId = "superuser-group"
    )
    public void consumeDomainEvents(ConsumerRecord<String, Object> record) {
        Object event = record.value();
        log.info("SuperUser Event Consumer -> Topic: {}, Payload: {}", record.topic(), event != null ? event.getClass().getSimpleName() : "null");

        if (event instanceof ShopCreatedEvent e) {
            log.info("SuperUser recorded new Shop/Business created: {} (ID: {}) for User: {}",
                    e.getShopName(), e.getShopId(), e.getUserId());

            com.whoami.launch.dto.BusinessResponseDTO b = com.whoami.launch.dto.BusinessResponseDTO.builder()
                    .businessId(e.getShopId())
                    .shopId(e.getShopId())
                    .userId(e.getUserId())
                    .businessName(e.getShopName())
                    .shopName(e.getShopName())
                    .mobileNumber(e.getMobileNumber())
                    .address(e.getAddress())
                    .latitude(e.getLatitude())
                    .longitude(e.getLongitude())
                    .totalProducts(e.getTotalProducts())
                    .totalReels(e.getTotalReels())
                    .totalServices(e.getTotalServices())
                    .status("OPEN")
                    .verificationStatus("PENDING")
                    .createdAt(LocalDateTime.now())
                    .build();

            BUSINESS_STORE.put(e.getShopId(), b);

        } else if (event instanceof BusinessVerifiedEvent e) {
            log.info("SuperUser recorded Business Verification: {} -> Status: {}",
                    e.getBusinessName(), e.getVerificationStatus());

            com.whoami.launch.dto.BusinessResponseDTO existing = BUSINESS_STORE.get(e.getBusinessId());
            if (existing != null) {
                existing.setVerificationStatus(e.getVerificationStatus());
                existing.setStatus("APPROVED".equalsIgnoreCase(e.getVerificationStatus()) ? "ACTIVE" : "SUSPENDED");
            }

        } else if (event instanceof ShopStatusChangedEvent e) {
            log.info("SuperUser recorded Shop Status Change for ID: {} -> New Status: {}",
                    e.getShopId(), e.getShopStatus());

            com.whoami.launch.dto.BusinessResponseDTO existing = BUSINESS_STORE.get(e.getShopId());
            if (existing != null && e.getShopStatus() != null) {
                existing.setStatus(e.getShopStatus().name());
            }

        } else if (event instanceof UserCreatedEvent e) {
            log.info("SuperUser recorded User Created event for Email: {}", e.getEmail());

            UserResponseDto dto = new UserResponseDto();
            dto.setUserId(e.getUserId() != null ? e.getUserId() : "USER_" + e.getEmail().hashCode());
            dto.setFullName(e.getFullName() != null ? e.getFullName() : e.getEmail().split("@")[0]);
            dto.setEmail(e.getEmail());
            dto.setVerified(e.isVerified());
            dto.setAccountNonLocked(true);
            dto.setCreatedAt(LocalDateTime.now());
            dto.setUpdatedAt(LocalDateTime.now());

            USER_STORE.put(dto.getUserId(), dto);
        }
    }
}
