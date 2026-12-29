package com.whoami.launch.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FeedItemDTO {
    private String feedItemId;
    private String itemType; // REEL, PRODUCT, SERVICE, DAILY_STATUS
    private String businessId;
    private String businessName;
    private String businessLogoUrl;
    private Double distanceKm;
    private LocalDateTime createdAt;
    private Object payload;
}
