package com.whoami.launch.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import com.locato.constants.events.service.ServiceCreatedEvent;
import com.locato.constants.events.service.ServiceDeletedEvent;
import com.locato.constants.events.service.ServiceUpdatedEvent;
import com.whoami.launch.config.MediaValidationService;
import com.whoami.launch.dto.PageResponse;
import com.whoami.launch.dto.ServiceResponseDTO;
import com.whoami.launch.dto.ServiceSummaryDTO;
import com.whoami.launch.entity.Business;
import com.whoami.launch.entity.BusinessAccessState;
import com.whoami.launch.entity.Service;
import com.whoami.launch.enums.BusinessCapability;
import com.whoami.launch.exception.MediaValidationException;
import com.whoami.launch.producer.ServiceEventProducer;
import com.whoami.launch.repository.BusinessAccessStateRepository;
import com.whoami.launch.repository.BusinessRepository;
import com.whoami.launch.repository.ServiceRepository;
import com.whoami.launch.service.BusinessAccessService;
import com.whoami.launch.service.ServiceService;

import lombok.RequiredArgsConstructor;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class ServiceServiceImpl implements ServiceService {

    private final ServiceRepository serviceRepository;
    private final MediaValidationService mediaValidationService;
    private final BusinessRepository businessRepository;
    private final BusinessAccessService businessAccessService;
    private final BusinessAccessStateRepository accessStateRepository;
    private final ServiceEventProducer serviceEventProducer;

    // ==================== CREATE SERVICE ====================

    @Override
    @Transactional
    public Service createService(Service service) {
        if (service == null) {
            throw new IllegalArgumentException("Service payload must not be null");
        }

        if (service.getBusinessId() == null || service.getBusinessId().isBlank()) {
            throw new IllegalArgumentException("Business ID / Shop ID is strictly required to create a service");
        }

        if (service.getName() == null || service.getName().trim().length() < 2) {
            throw new IllegalArgumentException("Service name is required and must be at least 2 characters");
        }

        if (service.getPrice() == null || service.getPrice() < 0) {
            throw new IllegalArgumentException("Valid service price is required");
        }

        if (service.getThumbnailUrl() == null) {
            service.setThumbnailUrl("");
        }
        if (service.getVideoUrl() == null) {
            service.setVideoUrl("");
        }
        if (service.getDescription() == null) {
            service.setDescription("");
        }
        if (service.getDuration() == null || service.getDuration().isBlank()) {
            service.setDuration("1 Hour");
        }
        if (service.getOrderType() == null || service.getOrderType().isBlank()) {
            service.setOrderType("STANDARD");
        }
        if (service.getSuggestion() == null || service.getSuggestion().isBlank()) {
            service.setSuggestion("DEFAULT");
        }
        if (service.getVisibility() == null || service.getVisibility().isBlank()) {
            service.setVisibility("PUBLIC");
        }
        if (service.getBadges() == null || service.getBadges().isBlank()) {
            service.setBadges("REGULAR");
        }
        if (service.getCategory() == null || service.getCategory().isBlank()) {
            service.setCategory("General");
        }

        if (service.getBusinessId() != null && !service.getBusinessId().isBlank()) {
            long currentServiceCount = serviceRepository.countByBusinessId(service.getBusinessId());
            businessAccessService.validateCreationAccess(
                    service.getBusinessId(),
                    BusinessCapability.SERVICE,
                    currentServiceCount);
        }

        Service savedService = serviceRepository.save(service);

        try {
            if (savedService.getBusinessId() != null) {
                businessRepository.findByBusinessId(savedService.getBusinessId())
                        .ifPresent(business ->
                                serviceEventProducer.publishServiceCreated(
                                        ServiceCreatedEvent.builder()
                                                .serviceId(savedService.getServiceId())
                                                .serviceName(savedService.getName())
                                                .serviceThumbnail(savedService.getThumbnailUrl())
                                                .serviceDescription(savedService.getDescription())
                                                .price(savedService.getPrice())
                                                .businessId(business.getBusinessId())
                                                .businessName(business.getBusinessName())
                                                .businessLogo(null)
                                                .businessBanner(null)
                                                .userId(business.getUserId())
                                                .build()
                                )
                        );
            }
        } catch (Exception ignored) {
        }

        return savedService;
    }

    // ==================== GET ALL SERVICES - PAGINATION ====================

    @Override
    public PageResponse<ServiceResponseDTO> getAllservices(
            Pageable pageable) {

        Page<Service> page = serviceRepository.findAll(pageable);

        return new PageResponse<>(
                page.getContent()
                        .stream()
                        .map(this::toResponseDTO)
                        .toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast());
    }

    // ==================== UPDATE SERVICE ====================

    @Override
    @Transactional
    public Service updateService(
            String serviceId,
            Service serviceDetails) {

        Service existingService = serviceRepository
                .findByServiceId(serviceId)
                .orElseThrow(() -> new RuntimeException(
                        "Service not found with id: " + serviceId));

        Business business = businessRepository
                .findByBusinessId(existingService.getBusinessId())
                .orElseThrow(() -> new RuntimeException(
                        "Business not found for service: "
                                + existingService.getServiceId()));

        BusinessAccessState accessState = accessStateRepository
                .findByBusinessId(existingService.getBusinessId())
                .orElseGet(() -> {
                    BusinessAccessState state = new BusinessAccessState();
                    state.setBusinessId(existingService.getBusinessId());
                    return state;
                });

        boolean enforceSubscriptionRestriction = false;
        boolean isSubscriptionActive = accessState.isSubscriptionActive();

        if (enforceSubscriptionRestriction && !isSubscriptionActive) {
            boolean attemptingRestrictedChanges =
                    (serviceDetails.getName() != null && !serviceDetails.getName().equals(existingService.getName())) ||
                    (serviceDetails.getDescription() != null && !serviceDetails.getDescription().equals(existingService.getDescription())) ||
                    (serviceDetails.getOrderType() != null && !serviceDetails.getOrderType().equals(existingService.getOrderType())) ||
                    (serviceDetails.getSuggestion() != null && !serviceDetails.getSuggestion().equals(existingService.getSuggestion())) ||
                    (serviceDetails.getVisibility() != null && !serviceDetails.getVisibility().equals(existingService.getVisibility())) ||
                    (serviceDetails.getBadges() != null && !serviceDetails.getBadges().equals(existingService.getBadges())) ||
                    (serviceDetails.getThumbnailUrl() != null && !serviceDetails.getThumbnailUrl().equals(existingService.getThumbnailUrl())) ||
                    (serviceDetails.getVideoUrl() != null && !serviceDetails.getVideoUrl().equals(existingService.getVideoUrl()));

            if (attemptingRestrictedChanges) {
                throw new IllegalStateException(
                        "Without an active subscription, only service price and duration can be updated."
                );
            }
        }

        List<String> changes = new ArrayList<>();

        if (serviceDetails.getName() != null) {
            existingService.setName(serviceDetails.getName());
            changes.add("name");
        }

        if (serviceDetails.getDescription() != null) {
            existingService.setDescription(serviceDetails.getDescription());
            changes.add("description");
        }

        if (serviceDetails.getPrice() != null) {
            existingService.setPrice(serviceDetails.getPrice());
            changes.add("price");
        }

        if (serviceDetails.getDuration() != null) {
            existingService.setDuration(serviceDetails.getDuration());
            changes.add("duration");
        }

        if (serviceDetails.getOrderType() != null) {
            existingService.setOrderType(serviceDetails.getOrderType());
            changes.add("orderType");
        }

        if (serviceDetails.getSuggestion() != null) {
            existingService.setSuggestion(serviceDetails.getSuggestion());
            changes.add("suggestion");
        }

        if (serviceDetails.getVisibility() != null) {
            existingService.setVisibility(serviceDetails.getVisibility());
            changes.add("visibility");
        }

        if (serviceDetails.getBadges() != null) {
            existingService.setBadges(serviceDetails.getBadges());
            changes.add("badges");
        }

        if (serviceDetails.getThumbnailUrl() != null) {
            existingService.setThumbnailUrl(serviceDetails.getThumbnailUrl());
            changes.add("thumbnail");
        }

        if (serviceDetails.getVideoUrl() != null) {
            existingService.setVideoUrl(serviceDetails.getVideoUrl());
            changes.add("video");
        }

        Service updatedService =
                serviceRepository.save(existingService);

        // Publish only when at least one field was updated.
        if (!changes.isEmpty()) {
            serviceEventProducer.publishServiceUpdated(
                    ServiceUpdatedEvent.builder()
                            .serviceId(updatedService.getServiceId())
                            .serviceName(updatedService.getName())
                            .serviceThumbnail(
                                    updatedService.getThumbnailUrl())
                            .serviceDescription(
                                    updatedService.getDescription())
                            .price(updatedService.getPrice())
                            .businessId(business.getBusinessId())
                            .businessName(business.getBusinessName())
                            .businessLogo(null)
                            .businessBanner(null)
                            .userId(business.getUserId())
                            .changes(String.join(",", changes))
                            .build());
        }

        return updatedService;
    }

    // ==================== GET SERVICE BY ID ====================

    @Override
    public Optional<Service> getServiceById(String serviceId) {
        return serviceRepository.findByServiceId(serviceId);
    }

    // ==================== GET SERVICES BY NAME ====================

    @Override
    public List<Service> getServicesByName(String serviceName) {
        return serviceRepository.findByServiceName(serviceName);
    }

    // ==================== SEARCH SERVICES ====================

    @Override
    public List<Service> searchServices(String serviceName) {
        return serviceRepository
                .findByServiceNameContaining(serviceName);
    }

    // ==================== GET SERVICES BY BUSINESS ====================

    @Override
    public List<Service> getServicesByBusinessId(String businessId) {
        return serviceRepository.findByBusinessId(businessId);
    }

    // ==================== GET SERVICES BY VISIBILITY ====================

    @Override
    public List<Service> getServicesByVisibility(String visibility) {
        return serviceRepository.findByVisibility(visibility);
    }

    // ==================== GET SERVICES BY BADGES ====================

    @Override
    public List<Service> getServicesByBadges(String badges) {
        return serviceRepository.findByBadges(badges);
    }

    // ==================== GET ALL SERVICES ====================

    @Override
    public List<Service> getAllServices() {
        return serviceRepository.findAll();
    }

    // ==================== DELETE SERVICE ====================

    @Override
    @Transactional
    public void deleteService(String serviceId) {

        Service service = serviceRepository
                .findByServiceId(serviceId)
                .orElseThrow(() -> new RuntimeException(
                        "Service not found with id: " + serviceId));

        Business business = businessRepository
                .findByBusinessId(service.getBusinessId())
                .orElseThrow(() -> new RuntimeException(
                        "Business not found for service: "
                                + service.getServiceId()));

        // Publish deletion event before deleting the database record.
        serviceEventProducer.publishServiceDeleted(
                ServiceDeletedEvent.builder()
                        .serviceId(service.getServiceId())
                        .serviceName(service.getName())
                        .serviceThumbnail(service.getThumbnailUrl())
                        .serviceVideo(service.getVideoUrl())
                        .businessId(business.getBusinessId())
                        .businessName(business.getBusinessName())
                        .businessLogo(business.getBusinessLogoUrl())
                        .businessBanner(business.getBannerUrl())
                        .userId(business.getUserId())
                        .build());

        serviceRepository.delete(service);
    }

    // ==================== RESPONSE DTO ====================

    @Override
    public ServiceResponseDTO toResponseDTO(Service service) {

        if (service == null) {
            return null;
        }

        String businessName = getBusinessName(service.getBusinessId());

        return new ServiceResponseDTO(
                service.getServiceId(),
                service.getBusinessId(),
                businessName,
                service.getName(),
                service.getPrice(),
                service.getDescription(),
                service.getDuration(),
                service.getOrderType(),
                service.getSuggestion(),
                service.getVisibility(),
                service.getBadges(),
                service.getThumbnailUrl(),
                null,
                service.getVideoUrl(),
                null);
    }

    // ==================== SUMMARY DTO ====================

    @Override
    public ServiceSummaryDTO toSummaryDTO(Service service) {

        if (service == null) {
            return null;
        }

        String businessName = getBusinessName(service.getBusinessId());

        return new ServiceSummaryDTO(
                service.getServiceId(),
                service.getName(),
                service.getBusinessId(),
                businessName,
                service.getPrice(),
                service.getDescription());
    }

    // ==================== BUSINESS NAME ====================

    private String getBusinessName(String businessId) {

        return businessRepository
                .findByBusinessId(businessId)
                .map(Business::getBusinessName)
                .orElse(null);
    }
}