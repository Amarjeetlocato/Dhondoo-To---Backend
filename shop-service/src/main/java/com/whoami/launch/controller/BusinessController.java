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
     * 1. GET ALL BUSINESSES
     */
    @GetMapping
    public ResponseEntity<List<Business>> getAllBusinesses() {
        return ResponseEntity.ok(businessService.getAllBusinesses());
    }

    /**
     * 2. GET BUSINESS BY ID
     */
    @GetMapping("/{businessId}")
    public ResponseEntity<Business> getBusinessById(@PathVariable String businessId) {
        Optional<Business> business = businessService.getBusinessById(businessId);
        return business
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

    /**
     * 4. GET PAYMENT METHODS
     */
    @GetMapping("/{businessId}/payment-methods")
    public ResponseEntity<Map<String, Object>> getPaymentMethods(@PathVariable String businessId) {
        return businessService.getBusinessById(businessId)
                .map(b -> {
                    Map<String, Object> res = new java.util.HashMap<>();
                    res.put("businessId", b.getBusinessId());
                    res.put("upiId", b.getUpiId());
                    res.put("upiId2", b.getUpiId2());
                    res.put("paymentQrCode1Url", b.getPaymentQrCode1Url());
                    res.put("paymentQrCode2Url", b.getPaymentQrCode2Url());
                    res.put("paymentNotes", b.getPaymentNotes());
                    return ResponseEntity.ok(res);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * 5. GET SEARCH BY NAME
     */
    @GetMapping("/search/name/{businessName}")
    public ResponseEntity<Business> getBusinessByName(@PathVariable String businessName) {
        Optional<Business> business = businessService.getBusinessByName(businessName);
        return business
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * 6. GET BUSINESSES BY USER ID
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Business>> getBusinessesByUserId(@PathVariable String userId) {
        return ResponseEntity.ok(businessService.getBusinessesByUserId(userId));
    }

    /**
     * 7. GET SEARCH BY QUERY
     */
    @GetMapping("/search/query")
    public ResponseEntity<List<Business>> searchBusinesses(@RequestParam String query) {
        return ResponseEntity.ok(businessService.searchBusinesses(query));
    }

    /**
     * 8. CREATE BUSINESS (Uses strictly validated CreateBusinessRequestDTO)
     */
    @PostMapping
    public ResponseEntity<Business> createBusiness(@Valid @RequestBody CreateBusinessRequestDTO request) {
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

        Business createdBusiness = businessService.createBusiness(business);
        return ResponseEntity.ok(createdBusiness);
    }

    /**
     * 9. UPDATE BUSINESS (Uses strictly validated UpdateBusinessRequestDTO - without location/address)
     */
    @RequestMapping(value = "/{businessId}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<Business> updateBusiness(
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
        businessDetails.setUpiId(request.getUpiId());
        businessDetails.setUpiId2(request.getUpiId2());
        businessDetails.setPaymentQrCode1Url(request.getPaymentQrCode1Url());
        businessDetails.setPaymentQrCode2Url(request.getPaymentQrCode2Url());
        businessDetails.setPaymentNotes(request.getPaymentNotes());
        businessDetails.setSocialLinks(request.getSocialLinks());
        if (request.getDailyStatus() != null) {
            businessDetails.setDailyStatus(request.getDailyStatus());
        }

        Business updatedBusiness = businessService.updateBusiness(businessId, businessDetails);
        if (updatedBusiness != null) {
            return ResponseEntity.ok(updatedBusiness);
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
     * 12. REQUEST DETAILS CHANGE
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
