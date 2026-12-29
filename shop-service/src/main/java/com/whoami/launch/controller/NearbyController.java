package com.whoami.launch.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.whoami.launch.dto.FeedItemDTO;
import com.whoami.launch.dto.NearbyBusinessDTO;
import com.whoami.launch.dto.NearbyProductDTO;
import com.whoami.launch.dto.NearbyReelDTO;
import com.whoami.launch.dto.NearbyServiceDTO;
import com.whoami.launch.service.NearbyService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/nearby")
@RequiredArgsConstructor
public class NearbyController {

    private final NearbyService nearbyService;

    private double clampRadius(Double radiusKm) {
        if (radiusKm == null || radiusKm <= 0) return 1.0;
        return Math.min(radiusKm, 9.0);
    }

    // ================= NEARBY SHOPS =================

    @GetMapping("/shops")
    public ResponseEntity<List<NearbyBusinessDTO>> getNearbyShops(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(defaultValue = "1") Double radiusKm,
            @RequestParam(defaultValue = "20") int limit) {

        return ResponseEntity.ok(
                nearbyService.findNearbyBusiness(
                        latitude,
                        longitude,
                        clampRadius(radiusKm),
                        limit
                )
        );
    }

    // ================= NEARBY PRODUCTS =================

    @GetMapping("/products")
    public ResponseEntity<List<NearbyProductDTO>> getNearbyProducts(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(defaultValue = "1") Double radiusKm,
            @RequestParam(defaultValue = "20") int limit) {

        return ResponseEntity.ok(
                nearbyService.findNearbyProducts(
                        latitude,
                        longitude,
                        clampRadius(radiusKm),
                        limit
                )
        );
    }

    // ================= NEARBY SERVICES =================

    @GetMapping("/services")
    public ResponseEntity<List<NearbyServiceDTO>> getNearbyServices(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(defaultValue = "1") Double radiusKm,
            @RequestParam(defaultValue = "20") int limit) {

        return ResponseEntity.ok(
                nearbyService.findNearbyServices(
                        latitude,
                        longitude,
                        clampRadius(radiusKm),
                        limit
                )
        );
    }

    // ================= NEARBY REELS =================

    @GetMapping("/reels")
    public ResponseEntity<List<NearbyReelDTO>> getNearbyReels(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(defaultValue = "1") Double radiusKm,
            @RequestParam(defaultValue = "20") int limit) {

        return ResponseEntity.ok(
                nearbyService.findNearbyReels(
                        latitude,
                        longitude,
                        clampRadius(radiusKm),
                        limit
                )
        );
    }

    // ================= UNIFIED BLENDED FEED =================

    @GetMapping("/feed")
    public ResponseEntity<List<FeedItemDTO>> getNearbyFeed(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(defaultValue = "1") Double radiusKm,
            @RequestParam(defaultValue = "20") int limit) {

        return ResponseEntity.ok(
                nearbyService.getBlendedFeed(
                        latitude,
                        longitude,
                        clampRadius(radiusKm),
                        limit
                )
        );
    }
}