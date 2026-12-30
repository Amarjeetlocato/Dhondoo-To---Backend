package com.whoami.launch.controller;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.whoami.launch.dto.ApiResponse;
import com.whoami.launch.dto.BusinessResponseDTO;
import com.whoami.launch.dto.BusinessStatusUpdateRequest;
import com.whoami.launch.dto.CreateBusinessRequestDTO;
import com.whoami.launch.dto.DailyStatusResponseDTO;
import com.whoami.launch.dto.UpdateBusinessRequestDTO;
import com.whoami.launch.entity.Business;
import com.whoami.launch.entity.BusinessAccessState;
import com.whoami.launch.repository.BusinessAccessStateRepository;
import com.whoami.launch.service.BusinessService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping({"/api/businesses", "/api/shops"})
public class BusinessController {

    private final BusinessService businessService;
    private final BusinessAccessStateRepository accessStateRepository;

    /**
     * 1. GET ALL BUSINESSES (Returns DTO with isVerified, isSubscriptionActive, isPaymentCompleted)
     */
    @GetMapping
    public ResponseEntity<List<BusinessResponseDTO>> getAllBusinesses() {
        List<BusinessResponseDTO> dtos = businessService.getAllBusinesses()
                .stream()
                .map(businessService::toResponseDTO)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * 2. GET BUSINESS BY ID (Returns DTO with isVerified, isSubscriptionActive, isPaymentCompleted)
     */
    @GetMapping("/{businessId}")
    public ResponseEntity<BusinessResponseDTO> getBusinessById(@PathVariable String businessId) {
        return businessService.getBusinessById(businessId)
                .map(businessService::toResponseDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * 3. GET ACCESS-STATE
     */
    @GetMapping("/{businessId}/access-state")
    public ResponseEntity<BusinessAccessState> getBusinessAccessState(@PathVariable String businessId) {
        BusinessAccessState state = null;
        try {
            state = accessStateRepository.findByBusinessId(businessId).orElse(null);
            if (state == null && (businessId.startsWith("USER_") || businessId.startsWith("user_"))) {
                List<Business> byUser = businessService.getBusinessesByUserId(businessId);
                if (byUser != null && !byUser.isEmpty() && byUser.get(0).getBusinessId() != null) {
                    state = accessStateRepository.findByBusinessId(byUser.get(0).getBusinessId()).orElse(null);
                }
            }
        } catch (Exception ignored) {
        }

        if (state == null) {
            state = new BusinessAccessState();
            state.setBusinessId(businessId);
            state.setVerified(false);
            state.setSubscriptionActive(false);
            state.setPaymentCompleted(false);
        }

        return ResponseEntity.ok(state);
    }

    private boolean isBlank(String str) {
        return str == null || str.trim().isEmpty() || "null".equalsIgnoreCase(str.trim());
    }

    private boolean hasPaymentDetails(Business b) {
        return !isBlank(b.getUpiId()) ||
               !isBlank(b.getUpiId2()) ||
               !isBlank(b.getPaymentNotes());
    }

    /**
     * 4. GET PAYMENT METHODS
     */
    @GetMapping("/{businessId}/payment-methods")
    public ResponseEntity<Map<String, Object>> getPaymentMethods(@PathVariable String businessId) {
        return businessService.getBusinessById(businessId)
                .map(b -> {
                    boolean isConfigured = hasPaymentDetails(b);
                    Map<String, Object> res = new java.util.HashMap<>();
                    res.put("businessId", b.getBusinessId());
                    res.put("configured", isConfigured);

                    if (!isConfigured) {
                        res.put("message", "Payment details (UPI ID / Notes) not configured for this shop");
                    }

                    res.put("upiId", b.getUpiId());
                    res.put("upiId2", b.getUpiId2());
                    res.put("paymentNotes", b.getPaymentNotes());
                    return ResponseEntity.ok(res);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * 5. GET SEARCH BY NAME
     */
    @GetMapping("/search/name/{businessName}")
    public ResponseEntity<BusinessResponseDTO> getBusinessByName(@PathVariable String businessName) {
        return businessService.getBusinessByName(businessName)
                .map(businessService::toResponseDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * 6. GET BUSINESSES BY USER ID (Returns DTO with isVerified, isSubscriptionActive, isPaymentCompleted)
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BusinessResponseDTO>> getBusinessesByUserId(@PathVariable String userId) {
        List<BusinessResponseDTO> dtos = businessService.getBusinessesByUserId(userId)
                .stream()
                .map(businessService::toResponseDTO)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * 7. GET SEARCH BY QUERY
     */
    @GetMapping("/search/query")
    public ResponseEntity<List<BusinessResponseDTO>> searchBusinesses(@RequestParam String query) {
        List<BusinessResponseDTO> dtos = businessService.searchBusinesses(query)
                .stream()
                .map(businessService::toResponseDTO)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * 8. CREATE BUSINESS (Returns DTO with isVerified, isSubscriptionActive, isPaymentCompleted)
     */
    @PostMapping
    public ResponseEntity<BusinessResponseDTO> createBusiness(@Valid @RequestBody CreateBusinessRequestDTO request) {
        Business business = new Business();
        business.setUserId(request.getUserId());
        business.setBusinessName(request.getBusinessName());
        business.setMobileNumber(request.getMobileNumber());
        business.setAddress(request.getAddress());
        business.setVillage(request.getVillage());
        business.setBlock(request.getBlock());
        business.setDistrict(request.getDistrict());
        business.setState(request.getState());
        business.setCountry(request.getCountry());
        business.setPincode(request.getPincode());
        business.setLatitude(request.getLatitude());
        business.setLongitude(request.getLongitude());
        business.setBusinessType(request.getBusinessType());
        if (request.getOpeningTime() != null && !request.getOpeningTime().isBlank()) {
            business.setOpeningTime(java.time.LocalTime.parse(request.getOpeningTime()));
        }
        if (request.getClosingTime() != null && !request.getClosingTime().isBlank()) {
            business.setClosingTime(java.time.LocalTime.parse(request.getClosingTime()));
        }
        business.setAcceptingOrders(request.getAcceptingOrders() != null ? request.getAcceptingOrders() : true);
        business.setAutoMode(request.getAutoMode() != null ? request.getAutoMode() : false);
        business.setBannerUrl(request.getBannerUrl());
        business.setBusinessLogoUrl(request.getBusinessLogoUrl());

        Business createdBusiness = businessService.createBusiness(business);
        return ResponseEntity.ok(businessService.toResponseDTO(createdBusiness));
    }

    /**
     * 9. UPDATE BUSINESS (Returns DTO with isVerified, isSubscriptionActive, isPaymentCompleted)
     */
    @RequestMapping(value = "/{businessId}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<BusinessResponseDTO> updateBusiness(
            @PathVariable String businessId,
            @Valid @RequestBody UpdateBusinessRequestDTO request) {

        Business businessDetails = new Business();
        if (request.getBusinessName() != null && !request.getBusinessName().isBlank()) {
            businessDetails.setBusinessName(request.getBusinessName());
        }
        if (request.getMobileNumber() != null && !request.getMobileNumber().isBlank()) {
            businessDetails.setMobileNumber(request.getMobileNumber());
        }
        if (request.getBusinessType() != null) businessDetails.setBusinessType(request.getBusinessType());
        if (request.getBusinessStatus() != null) businessDetails.setBusinessStatus(request.getBusinessStatus());
        if (request.getAcceptingOrders() != null) businessDetails.setAcceptingOrders(request.getAcceptingOrders());
        if (request.getHideProductsWhenClosed() != null) businessDetails.setHideProductsWhenClosed(request.getHideProductsWhenClosed());
        if (request.getAutoMode() != null) businessDetails.setAutoMode(request.getAutoMode());
        if (request.getOpeningTime() != null && !request.getOpeningTime().isBlank()) {
            businessDetails.setOpeningTime(java.time.LocalTime.parse(request.getOpeningTime()));
        }
        if (request.getClosingTime() != null && !request.getClosingTime().isBlank()) {
            businessDetails.setClosingTime(java.time.LocalTime.parse(request.getClosingTime()));
        }
        businessDetails.setBannerUrl(request.getBannerUrl());
        businessDetails.setBusinessLogoUrl(request.getBusinessLogoUrl());
        businessDetails.setUpiId(request.getUpiId());
        businessDetails.setUpiId2(request.getUpiId2());

        businessDetails.setPaymentNotes(request.getPaymentNotes());
        businessDetails.setSocialLinks(request.getSocialLinks());
        if (request.getDailyStatus() != null) {
            businessDetails.setDailyStatus(request.getDailyStatus());
        }

        Business updatedBusiness = businessService.updateBusiness(businessId, businessDetails);
        if (updatedBusiness != null) {
            return ResponseEntity.ok(businessService.toResponseDTO(updatedBusiness));
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * 10. DELETE BUSINESS
     */
    @DeleteMapping("/{businessId}")
    public ResponseEntity<Void> deleteBusiness(@PathVariable String businessId) {
        businessService.deleteBusiness(businessId);
        return ResponseEntity.noContent().build();
    }

    /**
     * 11. UPDATE BUSINESS STATUS
     */
    @PatchMapping("/{businessId}/status")
    public ResponseEntity<BusinessResponseDTO> updateBusinessStatus(
            @PathVariable String businessId,
            @RequestBody BusinessStatusUpdateRequest request) {

        Business business = businessService.updateBusinessStatus(businessId, request.getBusinessStatus());
        BusinessResponseDTO dto = businessService.toResponseDTO(business);
        return ResponseEntity.ok(dto);
    }

    /**
     * 12. GET DAILY STATUS BY BUSINESS ID
     */
    @GetMapping("/{businessId}/daily-status")
    public ResponseEntity<DailyStatusResponseDTO> getDailyStatus(@PathVariable String businessId) {
        return businessService.getBusinessById(businessId)
                .map(b -> {
                    boolean hasText = b.getDailyStatus() != null && !b.getDailyStatus().trim().isEmpty();
                    boolean hasImg = b.getDailyStatusImageUrl() != null && !b.getDailyStatusImageUrl().trim().isEmpty();
                    boolean isActive = hasText || hasImg;

                    DailyStatusResponseDTO dto = DailyStatusResponseDTO.builder()
                            .businessId(b.getBusinessId())
                            .businessName(b.getBusinessName())
                            .businessLogoUrl(b.getBusinessLogoUrl())
                            .dailyStatus(b.getDailyStatus())
                            .dailyStatusText(b.getDailyStatus())
                            .dailyStatusImageUrl(b.getDailyStatusImageUrl())
                            .dailyStatusBgColor(b.getDailyStatusBgColor())
                            .dailyStatusTime(b.getDailyStatusTime())
                            .hasActiveStatus(isActive)
                            .build();

                    return ResponseEntity.ok(dto);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * 13. DELETE / CLEAR DAILY STATUS BY BUSINESS ID
     */
    @DeleteMapping("/{businessId}/daily-status")
    public ResponseEntity<DailyStatusResponseDTO> deleteDailyStatus(@PathVariable String businessId) {
        Business businessDetails = new Business();
        businessDetails.setDailyStatus("");
        businessDetails.setDailyStatusImageUrl("");
        businessDetails.setDailyStatusBgColor("#FFFFFF");

        Business updated = businessService.updateBusiness(businessId, businessDetails);
        if (updated != null) {
            DailyStatusResponseDTO dto = DailyStatusResponseDTO.builder()
                    .businessId(updated.getBusinessId())
                    .businessName(updated.getBusinessName())
                    .businessLogoUrl(updated.getBusinessLogoUrl())
                    .dailyStatus("")
                    .dailyStatusText("")
                    .dailyStatusImageUrl("")
                    .dailyStatusBgColor("#FFFFFF")
                    .dailyStatusTime(null)
                    .hasActiveStatus(false)
                    .build();
            return ResponseEntity.ok(dto);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * 14. REQUEST DETAILS CHANGE
     */
    @PostMapping("/{businessId}/change-request")
    public ResponseEntity<ApiResponse<String>> requestBusinessDetailsChange(
            @PathVariable String businessId,
            @RequestBody Business changeDetails) {

        businessService.requestBusinessDetailsChange(businessId, changeDetails);
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Business details change request submitted successfully and is pending approval",
                        businessId));
    }
}
