package com.whoami.launch.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.whoami.launch.dto.FollowBusinessRequest;
import com.whoami.launch.service.BusinessService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class BusinessFollowerController {

    private final BusinessService businessService;

    @PostMapping("/api/business-follow/follow")
    public ResponseEntity<?> follow(
            @RequestBody FollowBusinessRequest request) {

        return ResponseEntity.ok(
                businessService.followBusiness(
                        request.getBusinessId(),
                        request.getUserId()));
    }

    @DeleteMapping("/api/business-follow/unfollow")
    public ResponseEntity<?> unfollow(
            @RequestBody FollowBusinessRequest request) {

        return ResponseEntity.ok(
                businessService.unfollowBusiness(
                        request.getBusinessId(),
                        request.getUserId()));
    }

    @GetMapping("/api/business-follow/status")
    public ResponseEntity<?> status(
            @RequestParam String businessId,
            @RequestParam String userId) {

        return ResponseEntity.ok(
                businessService.getFollowStatus(
                        businessId,
                        userId));
    }

    @PostMapping({"/api/businesses/{businessId}/follow", "/api/shops/{businessId}/follow"})
    public ResponseEntity<?> followByPath(
            @PathVariable String businessId,
            @RequestParam(required = false) String userId,
            @RequestBody(required = false) FollowBusinessRequest request) {

        String resolvedUserId = (userId != null && !userId.isBlank())
                ? userId
                : (request != null ? request.getUserId() : null);

        if (resolvedUserId == null || resolvedUserId.isBlank()) {
            throw new IllegalArgumentException("userId is required");
        }

        return ResponseEntity.ok(
                businessService.followBusiness(businessId, resolvedUserId));
    }

    @DeleteMapping({"/api/businesses/{businessId}/follow", "/api/shops/{businessId}/follow"})
    public ResponseEntity<?> unfollowByPath(
            @PathVariable String businessId,
            @RequestParam(required = false) String userId,
            @RequestBody(required = false) FollowBusinessRequest request) {

        String resolvedUserId = (userId != null && !userId.isBlank())
                ? userId
                : (request != null ? request.getUserId() : null);

        if (resolvedUserId == null || resolvedUserId.isBlank()) {
            throw new IllegalArgumentException("userId is required");
        }

        return ResponseEntity.ok(
                businessService.unfollowBusiness(businessId, resolvedUserId));
    }

    @GetMapping({"/api/businesses/{businessId}/follow", "/api/shops/{businessId}/follow"})
    public ResponseEntity<?> statusByPath(
            @PathVariable String businessId,
            @RequestParam(required = false) String userId) {

        return ResponseEntity.ok(
                businessService.getFollowStatus(businessId, userId));
    }
}