package com.whoami.billing.controller;

import com.whoami.billing.dto.response.SubscriptionResponse;
import com.whoami.billing.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/billing/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/{id}")
    public ResponseEntity<SubscriptionResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(subscriptionService.getById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<SubscriptionResponse>> getByCustomerId(@PathVariable String customerId) {
        return ResponseEntity.ok(subscriptionService.getByCustomerId(customerId));
    }

    @PutMapping("/{id}/pause")
    public ResponseEntity<SubscriptionResponse> pause(@PathVariable UUID id) {
        return ResponseEntity.ok(subscriptionService.pause(id));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<SubscriptionResponse> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(subscriptionService.cancel(id));
    }

    @PutMapping("/{id}/expire")
    public ResponseEntity<SubscriptionResponse> expire(@PathVariable UUID id) {
        return ResponseEntity.ok(subscriptionService.expire(id));
    }
}