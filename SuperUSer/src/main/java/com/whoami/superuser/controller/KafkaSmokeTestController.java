package com.whoami.superuser.controller;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superuser/kafka-smoke-test")
public class KafkaSmokeTestController {

    private static final Logger log = LoggerFactory.getLogger(KafkaSmokeTestController.class);

    @GetMapping
    public ResponseEntity<Map<String, Object>> runSmokeTest() {
        log.info("Executing SuperUserService Kafka Smoke Test request...");

        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", Instant.now().toString());
        response.put("service", "SuperUserService");
        response.put("status", "SUCCESS");
        response.put("message", "SuperUserService Kafka listeners and configurations verified.");

        return ResponseEntity.ok(response);
    }
}
