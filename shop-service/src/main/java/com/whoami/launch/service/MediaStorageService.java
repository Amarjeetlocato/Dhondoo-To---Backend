package com.whoami.launch.service;

import com.whoami.launch.config.CloudflareR2Config;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaStorageService {

    private final CloudflareR2Config r2Config;
    private final RestTemplate restTemplate = new RestTemplate();

    public void deleteMediaFile(String mediaUrl) {
        if (mediaUrl == null || mediaUrl.isBlank()) {
            return;
        }

        try {
            String publicUrl = r2Config.getPublicUrl();
            String fileKey = mediaUrl;
            if (publicUrl != null && !publicUrl.isBlank() && mediaUrl.startsWith(publicUrl)) {
                fileKey = mediaUrl.substring(publicUrl.length());
                if (fileKey.startsWith("/")) {
                    fileKey = fileKey.substring(1);
                }
            } else if (mediaUrl.contains("/")) {
                int idx = mediaUrl.indexOf(".com/");
                if (idx != -1) {
                    fileKey = mediaUrl.substring(idx + 5);
                }
            }

            String mediaApiUrl = r2Config.getMediaApiUrl();
            String token = r2Config.getMediaApiToken();

            if (mediaApiUrl != null && !mediaApiUrl.isBlank() && token != null && !token.isBlank()) {
                String deleteEndpoint = mediaApiUrl + "/delete?key=" + URLEncoder.encode(fileKey, StandardCharsets.UTF_8);
                HttpHeaders headers = new HttpHeaders();
                headers.set("Authorization", "Bearer " + token);
                HttpEntity<Void> entity = new HttpEntity<>(headers);

                ResponseEntity<String> response = restTemplate.exchange(deleteEndpoint, HttpMethod.DELETE, entity, String.class);
                log.info("Successfully deleted media file from Cloudflare R2 via Worker API: key={}, response={}", fileKey, response.getStatusCode());
            } else {
                log.warn("Cloudflare Media API URL or Token not configured. Skipped remote deletion for mediaUrl={}", mediaUrl);
            }
        } catch (Exception e) {
            log.error("Failed to delete media file from storage for url={}: {}", mediaUrl, e.getMessage());
        }
    }

    public void deleteMediaFiles(List<String> mediaUrls) {
        if (mediaUrls == null || mediaUrls.isEmpty()) {
            return;
        }
        for (String url : mediaUrls) {
            deleteMediaFile(url);
        }
    }
}
