package com.whoami.launch.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.locato.constants.events.customer.CustomerProfileCreatedEvent;
import com.locato.constants.events.customer.CustomerProfileUpdatedEvent;
import com.whoami.launch.entity.CustomerProfile;
import com.whoami.launch.repository.CustomerProfileRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerProfileEventConsumer {

    private final CustomerProfileRepository customerProfileRepository;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_CUSTOMER_EVENTS:customer-events}",
            groupId = "shop-customer-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void consumeCustomerProfileCreated(
            CustomerProfileCreatedEvent event) {

        log.info(
                "Received CUSTOMER_PROFILE_CREATED event. userId={}, fullName={}, email={}",
                event.getUserId(),
                event.getFullName(),
                event.getEmail()
        );

        if (event.getUserId() == null || event.getUserId().isBlank()) {
            log.warn("Ignoring customer event because userId is missing");
            return;
        }

        if (customerProfileRepository.existsByUserId(event.getUserId())) {
            log.info(
                    "CustomerProfile already exists for userId={}. Skipping.",
                    event.getUserId()
            );
            return;
        }

        CustomerProfile profile = new CustomerProfile();

        profile.setUserId(event.getUserId());
        profile.setFullName(event.getFullName());
        profile.setEmail(event.getEmail());

        CustomerProfile saved =
                customerProfileRepository.save(profile);

        log.info(
                "CustomerProfile created successfully. customerId={}, userId={}",
                saved.getCustomerId(),
                saved.getUserId()
        );
    }

    @KafkaListener(
            topics = "${KAFKA_TOPIC_CUSTOMER_EVENTS:customer-events}",
            groupId = "shop-customer-update-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void consumeCustomerProfileUpdated(
            CustomerProfileUpdatedEvent event) {

        if (event.getUserId() == null || event.getUserId().isBlank()) {
            return;
        }

        customerProfileRepository.findByUserId(event.getUserId()).ifPresent(profile -> {
            if (event.getFullName() != null) {
                profile.setFullName(event.getFullName());
            }
            if (event.getEmail() != null) {
                profile.setEmail(event.getEmail());
            }
            if (event.getLogoUrl() != null) {
                profile.setLogoUrl(event.getLogoUrl());
            }
            if (event.getCustomerBannerUrl() != null) {
                profile.setCustomerBannerUrl(event.getCustomerBannerUrl());
            }
            customerProfileRepository.save(profile);
            log.info("CustomerProfile updated via event for userId={}", event.getUserId());
        });
    }
}
