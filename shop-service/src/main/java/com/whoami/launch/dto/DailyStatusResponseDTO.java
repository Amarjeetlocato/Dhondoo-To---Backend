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
public class DailyStatusResponseDTO {

    private String businessId;
    private String businessName;
    private String businessLogoUrl;

    private String dailyStatus;
    private String dailyStatusText;
    private String dailyStatusImageUrl;
    private String dailyStatusBgColor;
    private LocalDateTime dailyStatusTime;

    private boolean hasActiveStatus;
}
