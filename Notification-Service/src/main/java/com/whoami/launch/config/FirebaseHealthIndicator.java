package com.whoami.launch.config;

import com.google.firebase.FirebaseApp;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class FirebaseHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        if (FirebaseApp.getApps().isEmpty()) {
            return Health.down()
                    .withDetail("firebase", "CRITICAL: firebase-config.json missing or FirebaseApp initialization failed")
                    .build();
        }
        return Health.up()
                .withDetail("firebase", "FirebaseApp initialized and active")
                .build();
    }
}
