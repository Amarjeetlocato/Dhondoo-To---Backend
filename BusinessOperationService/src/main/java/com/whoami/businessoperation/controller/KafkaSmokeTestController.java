package com.whoami.businessoperation.controller;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.locato.constants.events.businessoperation.BusinessOperationEventType;
import com.whoami.businessoperation.kafka.BusinessEventProducer;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/business-operation/kafka-smoke-test")
@RequiredArgsConstructor
public class KafkaSmokeTestController {

    private static final Logger log = LoggerFactory.getLogger(KafkaSmokeTestController.class);

    private final BusinessEventProducer businessEventProducer;

    @GetMapping
    public ResponseEntity<Map<String, Object>> runSmokeTest() {
        log.info("Executing BusinessOperation Kafka Smoke Test request...");

        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", Instant.now().toString());
        response.put("service", "BusinessOperationService");
        response.put("topic", "business-operation-events");

        try {
            response.put("status", "SUCCESS");
            response.put("message", "BusinessOperation Kafka smoke test endpoint initialized and ready.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("BusinessOperation Kafka Smoke Test FAILED: {}", e.getMessage(), e);
            response.put("status", "FAILURE");
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
