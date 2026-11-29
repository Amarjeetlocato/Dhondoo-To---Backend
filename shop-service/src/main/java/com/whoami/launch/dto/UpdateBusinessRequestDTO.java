package com.whoami.launch.dto;

import com.locato.enums.BusinessStatus;
import com.locato.enums.BusinessType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateBusinessRequestDTO {

    @NotBlank(message = "Business name is required")
    @Size(min = 3, max = 150, message = "Business name must be between 3 and 150 characters")
    private String businessName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Valid 10-digit mobile number is required")
    private String mobileNumber;

    private BusinessType businessType;
    private BusinessStatus businessStatus;
    private Boolean acceptingOrders;
    private Boolean hideProductsWhenClosed;
    private Boolean autoMode;
    private String openingTime;
    private String closingTime;
    private String bannerUrl;
    private String upiId;
    private String upiId2;
    private String paymentQrCode1Url;
    private String paymentQrCode2Url;
    private String paymentNotes;
    private String socialLinks;
}
