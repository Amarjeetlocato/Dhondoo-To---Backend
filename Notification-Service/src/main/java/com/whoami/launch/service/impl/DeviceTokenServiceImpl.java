package com.whoami.launch.service.impl;

import com.whoami.launch.dto.DeviceTokenSyncResponse;
import com.whoami.launch.entity.DeviceToken;
import com.whoami.launch.repository.DeviceTokenRepository;
import com.whoami.launch.service.DeviceTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class DeviceTokenServiceImpl
        implements DeviceTokenService {

    private final DeviceTokenRepository deviceTokenRepository;

    public DeviceTokenServiceImpl(
            DeviceTokenRepository deviceTokenRepository) {

        this.deviceTokenRepository =
                deviceTokenRepository;
    }

    @Override
    @Transactional
    public DeviceToken registerDeviceToken(
            String userId,
            String deviceToken,
            String deviceType) {

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required to register device token");
        }
        if (deviceToken == null || deviceToken.isBlank()) {
            throw new IllegalArgumentException("Device token is required");
        }

        String cleanUserId = userId.trim();
        String cleanToken = deviceToken.trim();
        String cleanDeviceType = (deviceType != null && !deviceType.isBlank()) ? deviceType.trim().toUpperCase() : "ANDROID";

        log.info(
                "Registering device token for user: {}, deviceType: {}",
                cleanUserId, cleanDeviceType
        );

        try {

            var existingToken =
                    deviceTokenRepository
                            .findFirstByDeviceTokenOrderByCreatedAtDesc(cleanToken);

            if (existingToken.isPresent()) {

                log.info(
                        "Device token already exists, " +
                        "updating user association to {}", cleanUserId
                );

                DeviceToken token =
                        existingToken.get();

                token.setUserId(cleanUserId);
                token.setDeviceType(cleanDeviceType);
                token.setIsActive(true);

                return deviceTokenRepository.save(token);
            }

            DeviceToken token =
                    DeviceToken.builder()
                            .userId(cleanUserId)
                            .deviceToken(cleanToken)
                            .deviceType(cleanDeviceType)
                            .isActive(true)
                            .build();

            return deviceTokenRepository.save(token);

        } catch (DataIntegrityViolationException ex) {

            log.warn(
                    "Concurrent registration detected " +
                    "for token. Fetching existing record."
            );

            return deviceTokenRepository
                    .findFirstByDeviceTokenOrderByCreatedAtDesc(cleanToken)
                    .map(existing -> {

                        existing.setUserId(cleanUserId);
                        existing.setDeviceType(cleanDeviceType);
                        existing.setIsActive(true);

                        return deviceTokenRepository
                                .save(existing);

                    })
                    .orElseThrow(() -> ex);
        }
    }

    @Override
    @Transactional
    public DeviceTokenSyncResponse syncDeviceToken(
            String userId,
            String deviceToken,
            String deviceType) {

        DeviceToken registered = registerDeviceToken(userId, deviceToken, deviceType);

        return DeviceTokenSyncResponse.builder()
                .deviceTokenId(registered.getDeviceTokenId())
                .userId(registered.getUserId())
                .deviceToken(registered.getDeviceToken())
                .deviceType(registered.getDeviceType())
                .isRegistered(true)
                .isActive(registered.getIsActive())
                .lastSyncedAt(registered.getUpdatedAt() != null ? registered.getUpdatedAt() : registered.getCreatedAt())
                .message("Device token successfully synchronized with server")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeviceToken> getActiveDeviceTokens(
            String userId) {

        List<DeviceToken> tokens = deviceTokenRepository
                .findByUserIdAndIsActiveTrue(userId);

        if ((tokens == null || tokens.isEmpty()) && userId != null && !userId.isBlank()) {
            if (userId.startsWith("USER_")) {
                tokens = deviceTokenRepository.findByUserIdAndIsActiveTrue(userId.substring(5));
            } else {
                tokens = deviceTokenRepository.findByUserIdAndIsActiveTrue("USER_" + userId);
            }
        }

        return tokens != null ? tokens : java.util.Collections.emptyList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeviceToken> getActiveDeviceTokensForUsers(
            List<String> userIds) {

        return deviceTokenRepository
                .findActiveTokensForUsers(userIds);
    }

    @Override
    @Transactional
    public void deactivateDeviceToken(
            String deviceTokenId) {

        log.info(
                "Deactivating device token: {}",
                deviceTokenId
        );

        deviceTokenRepository
                .deactivateToken(deviceTokenId);
    }

    @Override
    @Transactional
    public void deactivateDeviceTokenByString(
            String deviceToken) {

        if (deviceToken == null || deviceToken.isBlank()) {
            return;
        }

        String cleanToken = deviceToken.trim();
        log.info(
                "Deactivating device token string: {}",
                cleanToken
        );

        deviceTokenRepository
                .findFirstByDeviceTokenOrderByCreatedAtDesc(cleanToken)
                .ifPresent(token ->
                        deviceTokenRepository.deactivateToken(
                                token.getDeviceTokenId()
                        )
                );
    }

    @Override
    @Transactional
    public void removeDeviceToken(
            String userId,
            String deviceToken) {

        log.info(
                "Removing device token for user: {}",
                userId
        );

        deviceTokenRepository
                .findByUserIdAndDeviceToken(
                        userId,
                        deviceToken
                )
                .ifPresent(
                        deviceTokenRepository::delete
                );
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveTokens(
            String userId) {

        return deviceTokenRepository
                .countActiveTokens(userId) > 0;
    }

    @Override
    @Transactional
    public void deleteAllTokensForUser(
            String userId) {

        log.info(
                "Deleting all device tokens for user: {}",
                userId
        );

        deviceTokenRepository
                .deleteByUserId(userId);
    }
}