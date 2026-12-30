package com.whoami.launch.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import com.whoami.launch.dto.ApiResponse;
import com.whoami.launch.dto.CreateCustomerProfileRequestDTO;
import com.whoami.launch.dto.CustomerProfileResponseDTO;
import com.whoami.launch.dto.UpdateCustomerProfileRequestDTO;
import com.whoami.launch.entity.CustomerProfile;
import com.whoami.launch.service.CustomerProfileService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer-profiles")
@RequiredArgsConstructor
public class CustomerProfileController {

    private final CustomerProfileService customerProfileService;

    // ================= CREATE =================

    @PostMapping
    public ResponseEntity<ApiResponse<CustomerProfileResponseDTO>>
    createCustomerProfile(
            @Valid @RequestBody CreateCustomerProfileRequestDTO request) {

        CustomerProfile profile = new CustomerProfile();
        profile.setUserId(request.getUserId());
        profile.setFullName(request.getFullName());
        profile.setEmail(request.getEmail());
        profile.setLogoUrl(request.getLogoUrl());
        profile.setCustomerBannerUrl(request.getCustomerBannerUrl());

        CustomerProfile created = customerProfileService.createCustomerProfile(profile);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success(
                        "Customer profile created successfully",
                        customerProfileService.toResponseDTO(created)
                )
        );
    }

    // ================= GET ALL =================

    @GetMapping
    public ResponseEntity<ApiResponse<Page<CustomerProfileResponseDTO>>>
    getAllCustomerProfiles(Pageable pageable) {

        Page<CustomerProfileResponseDTO> profiles =
                customerProfileService
                        .getAllcustomers(pageable)
                        .getContent()
                        .stream()
                        .collect(
                                java.util.stream.Collectors.collectingAndThen(
                                        java.util.stream.Collectors.toList(),
                                        list -> new org.springframework.data.domain.PageImpl<>(
                                                list,
                                                pageable,
                                                list.size()
                                        )
                                )
                        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer profiles retrieved",
                        profiles
                )
        );
    }

    // ================= GET BY USER ID =================

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<CustomerProfileResponseDTO>>
    getCustomerProfileByUserId(
            @PathVariable String userId) {

        return customerProfileService
                .getCustomerProfileByUserId(userId)
                .map(profile ->
                        ResponseEntity.ok(
                                ApiResponse.success(
                                        "Customer profile retrieved",
                                        customerProfileService.toResponseDTO(profile)
                                )
                        )
                )
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(
                                        ApiResponse.error(
                                                "Customer profile not found"
                                        )
                                )
                );
    }

    // ================= GET BY EMAIL =================

    @GetMapping("/email/{email}")
    public ResponseEntity<ApiResponse<CustomerProfileResponseDTO>>
    getCustomerProfileByEmail(
            @PathVariable String email) {

        return customerProfileService
                .getCustomerProfileByEmail(email)
                .map(profile ->
                        ResponseEntity.ok(
                                ApiResponse.success(
                                        "Customer profile retrieved",
                                        customerProfileService.toResponseDTO(profile)
                                )
                        )
                )
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(
                                        ApiResponse.error(
                                                "Customer profile not found"
                                        )
                                )
                );
    }

    // ================= UPDATE (ENTITY & DTO) =================

    @RequestMapping(value = "/{customerId}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<ApiResponse<CustomerProfileResponseDTO>>
    updateCustomerProfile(
            @PathVariable String customerId,
            @RequestBody UpdateCustomerProfileRequestDTO request) {

        CustomerProfile details = new CustomerProfile();
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            details.setFullName(request.getFullName());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            details.setEmail(request.getEmail());
        }
        if (request.getLogoUrl() != null) {
            details.setLogoUrl(request.getLogoUrl());
        }
        if (request.getCustomerBannerUrl() != null) {
            details.setCustomerBannerUrl(request.getCustomerBannerUrl());
        }

        CustomerProfile updatedProfile =
                customerProfileService.updateCustomerProfile(
                        customerId,
                        details
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer profile updated successfully",
                        customerProfileService.toResponseDTO(updatedProfile)
                )
        );
    }

    // ================= DELETE =================

    @DeleteMapping("/{customerId}")
    public ResponseEntity<ApiResponse<Void>>
    deleteCustomerProfile(
            @PathVariable String customerId) {

        customerProfileService.deleteCustomerProfile(customerId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer profile deleted successfully",
                        null
                )
        );
    }

    // ================= INTERNAL - BY USER ID =================

    @GetMapping("/internal/user/{userId}")
    public ResponseEntity<ApiResponse<CustomerProfileResponseDTO>>
    getInternalCustomerProfileByUserId(
            @PathVariable String userId) {

        return customerProfileService
                .getCustomerProfileByUserId(userId)
                .map(profile ->
                        ResponseEntity.ok(
                                ApiResponse.success(
                                        "Customer profile retrieved",
                                        customerProfileService.toResponseDTO(profile)
                                )
                        )
                )
                .orElseGet(() ->
                        ResponseEntity.ok(
                                ApiResponse.error(
                                        "Customer profile not found"
                                )
                        )
                );
    }

    // ================= INTERNAL - BY EMAIL =================

    @GetMapping("/internal/email/{email}")
    public ResponseEntity<ApiResponse<CustomerProfileResponseDTO>>
    getInternalCustomerProfileByEmail(
            @PathVariable String email) {

        return customerProfileService
                .getCustomerProfileByEmail(email)
                .map(profile ->
                        ResponseEntity.ok(
                                ApiResponse.success(
                                        "Customer profile retrieved",
                                        customerProfileService.toResponseDTO(profile)
                                )
                        )
                )
                .orElseGet(() ->
                        ResponseEntity.ok(
                                ApiResponse.error(
                                        "Customer profile not found"
                                ))
                        );
    }

    // ================= INTERNAL - EXISTS =================

    @GetMapping("/internal/exists/{userId}")
    public ResponseEntity<ApiResponse<Boolean>>
    checkCustomerProfileExists(
            @PathVariable String userId) {

        boolean exists =
                customerProfileService
                        .getCustomerProfileByUserId(userId)
                        .isPresent();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Check completed",
                        exists
                )
        );
    }
}