package com.whoami.launch.dto;

import com.locato.enums.BusinessType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateBusinessRequestDTO {

    @NotBlank(message = "User ID is strictly required")
    private String userId;

    @NotBlank(message = "Business/Shop name is required")
    @Size(min = 3, max = 150, message = "Business name must be between 3 and 150 characters")
    private String businessName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Valid 10-digit mobile number is required")
    private String mobileNumber;

    @NotBlank(message = "Physical address is required")
    private String address;

    @NotBlank(message = "Village / Locality is required")
    private String village;

    @NotBlank(message = "Block is required")
    private String block;

    @NotBlank(message = "District is required")
    private String district;

    @NotBlank(message = "State is required")
    private String state;

    @NotBlank(message = "Country is required")
    private String country;

    @NotBlank(message = "Pincode is required")
    @Pattern(regexp = "^\\d{6}$", message = "Pincode must be 6 digits")
    private String pincode;

    @NotNull(message = "Physical GPS Latitude is required")
    @DecimalMin(value = "-90.0", message = "Invalid latitude")
    @DecimalMax(value = "90.0", message = "Invalid latitude")
    private Double latitude;

    @NotNull(message = "Physical GPS Longitude is required")
    @DecimalMin(value = "-180.0", message = "Invalid longitude")
    @DecimalMax(value = "180.0", message = "Invalid longitude")
    private Double longitude;

    @NotNull(message = "Business type is required")
    private BusinessType businessType;

    @NotBlank(message = "Opening time is required")
    private String openingTime;

    @NotBlank(message = "Closing time is required")
    private String closingTime;

    @NotNull(message = "Accepting orders flag is required")
    private Boolean acceptingOrders;

    @NotNull(message = "Auto mode flag is required")
    private Boolean autoMode;

    @NotBlank(message = "Banner URL is required")
    private String bannerUrl;

    private String businessLogoUrl;
}
