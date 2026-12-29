package com.whoami.launch.dto;

import com.locato.enums.BusinessStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NearbyBusinessDTO {

    private String businessId;
    private String businessName;
    private String userId;

    private String address;

    private Double latitude;
    private Double longitude;

    private Double distance;

    private String mobileNumber;

    private String bannerUrl;
    private String businessLogoUrl;
    private BusinessStatus businessStatus;
    private Boolean acceptingOrders;
}
