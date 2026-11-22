package com.whoami.launch.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;

@Slf4j
@Configuration
public class FirebaseConfig {

    @Bean
    public FirebaseApp firebaseApp() {
        if (!FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.getInstance();
        }

        try {
            InputStream is = null;
            String envPath = System.getenv("FIREBASE_CONFIG_PATH");
            if (envPath != null && !envPath.isBlank()) {
                java.io.File envFile = new java.io.File(envPath);
                if (envFile.exists()) {
                    log.info("Found Firebase config via FIREBASE_CONFIG_PATH at: {}", envPath);
                    is = new java.io.FileInputStream(envFile);
                }
            }

            if (is == null) {
                ClassPathResource resource = new ClassPathResource("firebase-config.json");
                if (resource.exists()) {
                    log.info("Found Firebase config in classpath: firebase-config.json");
                    is = resource.getInputStream();
                } else {
                    java.io.File externalFile = new java.io.File("/app/firebase-config.json");
                    if (externalFile.exists()) {
                        log.info("Found Firebase config at /app/firebase-config.json");
                        is = new java.io.FileInputStream(externalFile);
                    }
                }
            }

            if (is != null) {
                try (InputStream stream = is) {
                    GoogleCredentials credentials = GoogleCredentials.fromStream(stream);
                    FirebaseOptions options = FirebaseOptions.builder()
                            .setCredentials(credentials)
                            .build();

                    log.info("Firebase App initialized successfully");
                    return FirebaseApp.initializeApp(options);
                }
            } else {
                log.warn("Firebase config file not found (checked FIREBASE_CONFIG_PATH, classpath, and /app/firebase-config.json)");
            }
        } catch (Exception e) {
            log.error("Firebase App initialization failed: {}", e.getMessage(), e);
        }
        return null;
    }

    @Bean
    @ConditionalOnBean(FirebaseApp.class)
    public FirebaseMessaging firebaseMessaging(FirebaseApp firebaseApp) {
        if (firebaseApp == null) {
            return null;
        }
        return FirebaseMessaging.getInstance(firebaseApp);
    }
}
