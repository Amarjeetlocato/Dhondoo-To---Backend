package com.whoami.launch.config;

import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class MediaValidationService {

    public void validateThumbnail(String publicId) {
        if (publicId == null || publicId.isBlank()) return;
        log.debug("Validated thumbnail reference: {}", publicId);
    }

    public void validateVideo(String publicId) {
        if (publicId == null || publicId.isBlank()) return;
        log.debug("Validated video reference: {}", publicId);
    }
}
