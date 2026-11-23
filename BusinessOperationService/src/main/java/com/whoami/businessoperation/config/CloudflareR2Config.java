package com.whoami.businessoperation.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import lombok.Getter;

@Configuration
@Getter
public class CloudflareR2Config {

    @Value("${cloudflare.r2.account-id:}")
    private String accountId;

    @Value("${cloudflare.r2.access-key-id:}")
    private String accessKeyId;

    @Value("${cloudflare.r2.secret-access-key:}")
    private String secretAccessKey;

    @Value("${cloudflare.r2.bucket-name:development}")
    private String bucketName;

    @Value("${cloudflare.r2.public-url:https://media.dhondooto.com}")
    private String publicUrl;

    @Value("${cloudflare.media-api.url:https://dhondooto-media-api.workers.dev}")
    private String mediaApiUrl;

    @Value("${cloudflare.media-api.token:}")
    private String mediaApiToken;
}
