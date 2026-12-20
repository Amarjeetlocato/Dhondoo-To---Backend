package com.whoami.launch.controller;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.locato.constants.events.chat.ChatNotificationEvent;
import com.whoami.launch.service.NotificationProducer;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/chat/kafka-smoke-test")
@RequiredArgsConstructor
public class KafkaSmokeTestController {

    private static final Logger log = LoggerFactory.getLogger(KafkaSmokeTestController.class);

    private final NotificationProducer notificationProducer;

    @GetMapping
    public ResponseEntity<Map<String, Object>> runSmokeTest() {
        log.info("Executing Kafka Smoke Test request...");

        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", Instant.now().toString());
        response.put("service", "Servicechat");
        response.put("topic", "notification-topic");

        try {
            ChatNotificationEvent testEvent = new ChatNotificationEvent();
            testEvent.setSenderId("smoke-test-sender");
            testEvent.setReceiverId("smoke-test-receiver");
            testEvent.setConversationId("smoke-test-conv-001");
            testEvent.setSenderName("SmokeTestRunner");
            testEvent.setMessagePreview("Automated Kafka Smoke Test Event at " + Instant.now());

            notificationProducer.sendNotification(testEvent);

            response.put("status", "SUCCESS");
            response.put("message", "Kafka smoke test event published successfully!");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Kafka Smoke Test FAILED: {}", e.getMessage(), e);
            response.put("status", "FAILURE");
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
