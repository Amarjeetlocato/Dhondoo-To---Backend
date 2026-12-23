package com.whoami.launch.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceTokenSyncResponse {

    private String deviceTokenId;
    private String userId;
    private String deviceToken;
    private String deviceType;
    private Boolean isRegistered;
    private Boolean isActive;
    private LocalDateTime lastSyncedAt;
    private String message;
}
