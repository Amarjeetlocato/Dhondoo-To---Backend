package com.whoami.launch.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BusinessSummaryDTO {

    private String businessId;
    private String businessName;
    private String userId;

    private String village;
    private String district;
    private String pincode;

    private Double latitude;
    private Double longitude;

    private String address;
    private String mobileNumber;

    private String bannerUrl;
    private String businessLogoUrl;
}

