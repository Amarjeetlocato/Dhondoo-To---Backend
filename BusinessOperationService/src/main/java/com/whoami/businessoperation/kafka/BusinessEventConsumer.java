package com.whoami.businessoperation.kafka;

import com.locato.constants.events.business.BusinessCreatedEvent;
import com.locato.constants.events.businessoperation.ApplicationCreatedEvent;
import com.locato.constants.events.businessoperation.ApplicationCreationRequestedEvent;
import com.locato.constants.events.businessoperation.ApplicationSubmittedEvent;
import com.locato.constants.events.businessoperation.BusinessOperationEventType;
import com.locato.constants.events.businessoperation.VerificationApprovedEvent;
import com.locato.constants.events.businessoperation.VerificationRejectedEvent;
import com.locato.constants.events.businessoperation.VerificationReuploadRequiredEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.businessoperation.domain.entity.BusinessApplication;
import com.whoami.businessoperation.domain.entity.BusinessVerification;
import com.whoami.businessoperation.domain.enums.BusinessApplicationStatus;
import com.whoami.businessoperation.domain.enums.BusinessOperationalStatus;
import com.whoami.businessoperation.domain.enums.BusinessType;
import com.whoami.businessoperation.domain.enums.VerificationStatus;
import com.whoami.businessoperation.dto.request.CreateBusinessApplicationRequest;
import com.whoami.businessoperation.repository.BusinessApplicationRepository;
import com.whoami.businessoperation.repository.BusinessVerificationRepository;
import com.whoami.businessoperation.service.BusinessApplicationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BusinessEventConsumer {

    private final BusinessApplicationService businessApplicationService;
    private final BusinessApplicationRepository businessApplicationRepository;
    private final BusinessVerificationRepository businessVerificationRepository;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_BUSINESS_EVENTS:business-events}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consumeBusinessEvent(
            BusinessCreatedEvent event,
            Acknowledgment acknowledgment) {

        log.info(
                "Received business event: eventId={}, eventType={}, businessId={}, userId={}",
                event.getEventId(),
                event.getEventType(),
                event.getBusinessId(),
                event.getUserId()
        );

        try {
            if (event.getBusinessId() != null && !businessApplicationRepository.existsByBusinessId(event.getBusinessId())) {
                CreateBusinessApplicationRequest request = CreateBusinessApplicationRequest.builder()
                        .businessId(event.getBusinessId())
                        .ownerUserId(event.getUserId())
                        .businessType(BusinessType.RETAIL)
                        .businessName(event.getBusinessName())
                        .phone(event.getMobileNumber())
                        .description("Auto-created application for " + event.getBusinessName())
                        .build();
                businessApplicationService.createApplication(request);
                log.info("Auto-created draft BusinessApplication from BusinessCreatedEvent for businessId={}", event.getBusinessId());
            }
        } catch (Exception e) {
            log.warn("Could not auto-create application from BusinessCreatedEvent for {}: {}", event.getBusinessId(), e.getMessage());
        }

        acknowledgment.acknowledge();
    }

    @KafkaListener(
            topics = "${KAFKA_TOPIC_BUSINESS_OPERATION_EVENTS:business-operation-events}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consumeBusinessOperationEvent(
            ConsumerRecord<String, Object> record,
            Acknowledgment acknowledgment) {

        try {

            Object event = record.value();

            if (event instanceof ApplicationCreationRequestedEvent requestEvent) {

                log.info(
                        "Received application creation request: eventId={}, businessId={}, userId={}",
                        requestEvent.getEventId(),
                        requestEvent.getBusinessId(),
                        requestEvent.getUserId()
                );

                if (BusinessOperationEventType.APPLICATION_CREATION_REQUESTED
                        .equals(requestEvent.getEventType())) {

                    CreateBusinessApplicationRequest request =
                            CreateBusinessApplicationRequest.builder()
                                    .businessId(
                                            requestEvent.getBusinessId()
                                    )
                                    .ownerUserId(
                                            requestEvent.getUserId()
                                    )
                                    .businessType(
                                            BusinessType.valueOf(
                                                    requestEvent.getBusinessType()
                                            )
                                    )
                                    .businessName(
                                            requestEvent.getBusinessName()
                                    )
                                    .description(
                                            requestEvent.getDescription()
                                    )
                                    .phone(
                                            requestEvent.getPhone()
                                    )
                                    .email(
                                            requestEvent.getEmail()
                                    )
                                    .address(
                                            requestEvent.getAddress()
                                    )
                                    .latitude(
                                            requestEvent.getLatitude()
                                    )
                                    .longitude(
                                            requestEvent.getLongitude()
                                    )
                                    .build();

                    businessApplicationService.createApplication(request);

                    log.info(
                            "Business application created from request event: businessId={}",
                            requestEvent.getBusinessId()
                    );
                }

            } else if (event instanceof ApplicationCreatedEvent applicationCreatedEvent) {

                log.info(
                        "Received application created event: eventId={}, eventType={}, businessId={}, applicationId={}",
                        applicationCreatedEvent.getEventId(),
                        applicationCreatedEvent.getEventType(),
                        applicationCreatedEvent.getBusinessId(),
                        applicationCreatedEvent.getApplicationId()
                );

            } else if (event instanceof ApplicationSubmittedEvent applicationSubmittedEvent) {

                log.info(
                        "Received application submitted event: eventId={}, eventType={}, businessId={}, applicationId={}",
                        applicationSubmittedEvent.getEventId(),
                        applicationSubmittedEvent.getEventType(),
                        applicationSubmittedEvent.getBusinessId(),
                        applicationSubmittedEvent.getApplicationId()
                );

            } else if (event instanceof VerificationApprovedEvent verificationApprovedEvent) {

                log.info(
                        "Received verification approved event: eventId={}, eventType={}, businessId={}, applicationId={}, verificationId={}",
                        verificationApprovedEvent.getEventId(),
                        verificationApprovedEvent.getEventType(),
                        verificationApprovedEvent.getBusinessId(),
                        verificationApprovedEvent.getApplicationId(),
                        verificationApprovedEvent.getVerificationId()
                );

                if (BusinessOperationEventType.VERIFICATION_APPROVED
                        .equals(verificationApprovedEvent.getEventType())) {

                    java.time.LocalDateTime now = java.time.LocalDateTime.now();

                    BusinessApplication app = businessApplicationRepository
                            .findByBusinessId(verificationApprovedEvent.getBusinessId()).orElse(null);
                    if (app != null) {
                        app.setApplicationStatus(BusinessApplicationStatus.APPROVED);
                        app.setOperationalStatus(BusinessOperationalStatus.ACTIVE);
                        app.setApprovedAt(now);
                        businessApplicationRepository.save(app);
                    }

                    BusinessVerification ver = businessVerificationRepository
                            .findByBusinessId(verificationApprovedEvent.getBusinessId()).orElse(null);
                    if (ver != null) {
                        ver.setVerificationStatus(VerificationStatus.VERIFICATION_APPROVED);
                        ver.setApprovedAt(now);
                        businessVerificationRepository.save(ver);
                    }

                    log.info(
                            "Business application approved after verification event: businessId={}",
                            verificationApprovedEvent.getBusinessId()
                    );
                }

            } else if (event instanceof VerificationRejectedEvent verificationRejectedEvent) {

                log.info(
                        "Received verification rejected event: eventId={}, eventType={}, businessId={}, applicationId={}, verificationId={}",
                        verificationRejectedEvent.getEventId(),
                        verificationRejectedEvent.getEventType(),
                        verificationRejectedEvent.getBusinessId(),
                        verificationRejectedEvent.getApplicationId(),
                        verificationRejectedEvent.getVerificationId()
                );

                if (BusinessOperationEventType.VERIFICATION_REJECTED
                        .equals(verificationRejectedEvent.getEventType())) {

                    java.time.LocalDateTime now = java.time.LocalDateTime.now();

                    BusinessApplication app = businessApplicationRepository
                            .findByBusinessId(verificationRejectedEvent.getBusinessId()).orElse(null);
                    if (app != null) {
                        app.setApplicationStatus(BusinessApplicationStatus.REJECTED);
                        app.setRejectedAt(now);
                        businessApplicationRepository.save(app);
                    }

                    BusinessVerification ver = businessVerificationRepository
                            .findByBusinessId(verificationRejectedEvent.getBusinessId()).orElse(null);
                    if (ver != null) {
                        ver.setVerificationStatus(VerificationStatus.REJECTED);
                        ver.setRejectedAt(now);
                        businessVerificationRepository.save(ver);
                    }

                    log.info(
                            "Business application rejected after verification event: businessId={}",
                            verificationRejectedEvent.getBusinessId()
                    );
                }

            } else if (event instanceof VerificationReuploadRequiredEvent verificationReuploadRequiredEvent) {

                log.info(
                        "Received verification reupload required event: eventId={}, eventType={}, businessId={}, applicationId={}, verificationId={}",
                        verificationReuploadRequiredEvent.getEventId(),
                        verificationReuploadRequiredEvent.getEventType(),
                        verificationReuploadRequiredEvent.getBusinessId(),
                        verificationReuploadRequiredEvent.getApplicationId(),
                        verificationReuploadRequiredEvent.getVerificationId()
                );

                if (BusinessOperationEventType.VERIFICATION_REUPLOAD_REQUIRED
                        .equals(verificationReuploadRequiredEvent.getEventType())) {

                    BusinessApplication app = businessApplicationRepository
                            .findByBusinessId(verificationReuploadRequiredEvent.getBusinessId()).orElse(null);
                    if (app != null) {
                        app.setApplicationStatus(BusinessApplicationStatus.REUPLOAD_REQUIRED);
                        businessApplicationRepository.save(app);
                    }

                    BusinessVerification ver = businessVerificationRepository
                            .findByBusinessId(verificationReuploadRequiredEvent.getBusinessId()).orElse(null);
                    if (ver != null) {
                        ver.setVerificationStatus(VerificationStatus.REUPLOAD_REQUIRED);
                        businessVerificationRepository.save(ver);
                    }

                    log.info(
                            "Business application marked for reupload after verification event: businessId={}",
                            verificationReuploadRequiredEvent.getBusinessId()
                    );
                }

            } else {

                log.debug(
                        "Ignoring unsupported business operation event: {}",
                        event.getClass().getName()
                );
            }

            acknowledgment.acknowledge();

        } catch (Exception exception) {

            log.error(
                    "Failed to process business operation event",
                    exception
            );

            throw exception;
        }
    }
}