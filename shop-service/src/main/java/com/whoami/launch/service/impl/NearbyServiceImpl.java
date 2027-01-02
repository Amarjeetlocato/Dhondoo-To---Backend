package com.whoami.launch.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.whoami.launch.dto.FeedItemDTO;
import com.whoami.launch.dto.NearbyBusinessDTO;
import com.whoami.launch.dto.NearbyProductDTO;
import com.whoami.launch.dto.NearbyReelDTO;
import com.whoami.launch.dto.NearbyServiceDTO;
import com.whoami.launch.entity.Business;
import com.whoami.launch.entity.Location;
import com.whoami.launch.repository.BusinessRepository;
import com.whoami.launch.repository.ProductRepository;
import com.whoami.launch.repository.ReelRepository;
import com.whoami.launch.repository.ServiceRepository;
import com.whoami.launch.service.LocationService;
import com.whoami.launch.service.NearbyService;
import com.whoami.launch.util.DistanceCalculator;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NearbyServiceImpl implements NearbyService {

    private static final double KM_PER_DEGREE_LAT = 111.045;

    private final BusinessRepository businessRepository;
    private final ProductRepository productRepository;
    private final ServiceRepository serviceRepository;
    private final ReelRepository reelRepository;
    private final LocationService locationService;

    // =========================================================
    // EXISTING USER-BASED METHODS
    // =========================================================

    @Override
    public List<NearbyBusinessDTO> findNearbyBusiness(
            String userId,
            Double radiusKm,
            int limit) {

        Optional<Location> userLocation =
                locationService.getLocationsByUserId(userId)
                        .stream()
                        .findFirst();

        if (userLocation.isEmpty()
                || userLocation.get().getLatitude() == null
                || userLocation.get().getLongitude() == null) {

            return List.of();
        }

        Location location = userLocation.get();

        return findNearbyBusiness(
                location.getLatitude(),
                location.getLongitude(),
                radiusKm,
                limit
        );
    }

    @Override
    public List<NearbyProductDTO> findNearbyProducts(
            String userId,
            Double radiusKm,
            int limit) {

        Optional<Location> userLocation =
                locationService.getLocationsByUserId(userId)
                        .stream()
                        .findFirst();

        if (userLocation.isEmpty()
                || userLocation.get().getLatitude() == null
                || userLocation.get().getLongitude() == null) {

            return List.of();
        }

        Location location = userLocation.get();

        return findNearbyProducts(
                location.getLatitude(),
                location.getLongitude(),
                radiusKm,
                limit
        );
    }

    @Override
    public List<NearbyServiceDTO> findNearbyServices(
            String userId,
            Double radiusKm,
            int limit) {

        Optional<Location> userLocation =
                locationService.getLocationsByUserId(userId)
                        .stream()
                        .findFirst();

        if (userLocation.isEmpty()
                || userLocation.get().getLatitude() == null
                || userLocation.get().getLongitude() == null) {

            return List.of();
        }

        Location location = userLocation.get();

        return findNearbyServices(
                location.getLatitude(),
                location.getLongitude(),
                radiusKm,
                limit
        );
    }

    @Override
    public List<NearbyReelDTO> findNearbyReels(
            String userId,
            Double radiusKm,
            int limit) {

        Optional<Location> userLocation =
                locationService.getLocationsByUserId(userId)
                        .stream()
                        .findFirst();

        if (userLocation.isEmpty()
                || userLocation.get().getLatitude() == null
                || userLocation.get().getLongitude() == null) {

            return List.of();
        }

        Location location = userLocation.get();

        return findNearbyReels(
                location.getLatitude(),
                location.getLongitude(),
                radiusKm,
                limit
        );
    }

    // =========================================================
    // ANONYMOUS / PUBLIC COORDINATE-BASED METHODS (BOUNDING-BOX + BATCHED)
    // =========================================================

    private List<Business> findCandidateBusinesses(
            double latitude,
            double longitude,
            double radiusKm) {

        double paddedRadius = radiusKm * 1.05;
        double latDelta = paddedRadius / KM_PER_DEGREE_LAT;
        double minLat = Math.max(-90.0, latitude - latDelta);
        double maxLat = Math.min(90.0, latitude + latDelta);

        double cosLat = Math.max(0.01, Math.cos(Math.toRadians(latitude)));
        double lngDelta = paddedRadius / (KM_PER_DEGREE_LAT * cosLat);
        double minLng = longitude - lngDelta;
        double maxLng = longitude + lngDelta;

        if (minLng < -180.0 || maxLng > 180.0) {
            return businessRepository.findAllWithCoordinates();
        }

        return businessRepository.findWithinBoundingBox(minLat, maxLat, minLng, maxLng);
    }

    @Override
    public List<NearbyBusinessDTO> findNearbyBusiness(
            Double latitude,
            Double longitude,
            Double radiusKm,
            int limit) {

        if (!isValidCoordinates(latitude, longitude)) {
            return List.of();
        }

        double safeRadius = normalizeRadius(radiusKm);
        int safeLimit = normalizeLimit(limit);

        return findCandidateBusinesses(latitude, longitude, safeRadius)
                .stream()
                .map(business -> {
                    double distance = DistanceCalculator.calculateDistance(
                            latitude,
                            longitude,
                            business.getLatitude(),
                            business.getLongitude());

                    return new NearbyBusinessDTO(
                            business.getBusinessId(),
                            business.getBusinessName(),
                            business.getUserId(),
                            business.getAddress(),
                            business.getLatitude(),
                            business.getLongitude(),
                            distance,
                            business.getMobileNumber(),
                            business.getBannerUrl(),
                            business.getBusinessLogoUrl(),
                            business.getBusinessStatus(),
                            business.getAcceptingOrders());
                })
                .filter(dto -> dto.getDistance() <= safeRadius)
                .sorted((a, b) -> Double.compare(a.getDistance(), b.getDistance()))
                .limit(safeLimit)
                .collect(Collectors.toList());
    }

    @Override
    public List<NearbyProductDTO> findNearbyProducts(
            Double latitude,
            Double longitude,
            Double radiusKm,
            int limit) {

        if (!isValidCoordinates(latitude, longitude)) {
            return List.of();
        }

        double safeRadius = normalizeRadius(radiusKm);
        int safeLimit = normalizeLimit(limit);

        Map<String, BusinessDistance> nearbyBusinesses =
                findNearbyBusinessMap(latitude, longitude, safeRadius, false);

        if (nearbyBusinesses.isEmpty()) {
            return List.of();
        }

        return productRepository.findByBusinessIdIn(nearbyBusinesses.keySet())
                .stream()
                .map(product -> {
                    BusinessDistance bd = nearbyBusinesses.get(product.getBusinessId());
                    if (bd == null) {
                        return null;
                        }
                    List<String> images = product.getProductImages();
                    String firstImage = (images != null && !images.isEmpty()) ? images.get(0) : null;
                    String stockStatus = product.getStockStatus() != null ? product.getStockStatus().name() : "AVAILABLE";
                    String visibility = product.getVisibility() != null ? product.getVisibility().name() : "PUBLIC";
                    return new NearbyProductDTO(
                            product.getProductId(),
                            product.getProductName(),
                            product.getBusinessId(),
                            product.getProductPrice(),
                            product.getProductDescription(),
                            bd.distance(),
                            images,
                            firstImage,
                            stockStatus,
                            product.getQuantity(),
                            visibility);
                })
                .filter(Objects::nonNull)
                .filter(dto -> dto.getVisibility() == null || "PUBLIC".equalsIgnoreCase(dto.getVisibility()))
                .sorted((a, b) -> Double.compare(a.getDistance(), b.getDistance()))
                .limit(safeLimit)
                .collect(Collectors.toList());
    }

    @Override
    public List<NearbyServiceDTO> findNearbyServices(
            Double latitude,
            Double longitude,
            Double radiusKm,
            int limit) {

        if (!isValidCoordinates(latitude, longitude)) {
            return List.of();
        }

        double safeRadius = normalizeRadius(radiusKm);
        int safeLimit = normalizeLimit(limit);

        Map<String, BusinessDistance> nearbyBusinesses =
                findNearbyBusinessMap(latitude, longitude, safeRadius, false);

        if (nearbyBusinesses.isEmpty()) {
            return List.of();
        }

        return serviceRepository.findByBusinessIdIn(nearbyBusinesses.keySet())
                .stream()
                .map(service -> {
                    BusinessDistance bd = nearbyBusinesses.get(service.getBusinessId());
                    if (bd == null) {
                        return null;
                    }
                    String visibility = service.getVisibility() != null ? service.getVisibility() : "PUBLIC";
                    return new NearbyServiceDTO(
                            service.getServiceId(),
                            service.getName(),
                            service.getBusinessId(),
                            bd.business().getBusinessName(),
                            service.getPrice(),
                            service.getDescription(),
                            bd.distance(),
                            service.getThumbnailUrl(),
                            service.getVideoUrl(),
                            "AVAILABLE",
                            visibility);
                })
                .filter(Objects::nonNull)
                .filter(dto -> dto.getVisibility() == null || "PUBLIC".equalsIgnoreCase(dto.getVisibility()))
                .sorted((a, b) -> Double.compare(a.getDistance(), b.getDistance()))
                .limit(safeLimit)
                .collect(Collectors.toList());
    }

    @Override
    public List<NearbyReelDTO> findNearbyReels(
            Double latitude,
            Double longitude,
            Double radiusKm,
            int limit) {

        if (!isValidCoordinates(latitude, longitude)) {
            return List.of();
        }

        double safeRadius = normalizeRadius(radiusKm);
        int safeLimit = normalizeLimit(limit);

        /*
         * Reels remain visible even when the business is CLOSED.
         */
        Map<String, BusinessDistance> nearbyBusinesses =
                findNearbyBusinessMap(latitude, longitude, safeRadius, true);

        if (nearbyBusinesses.isEmpty()) {
            return List.of();
        }

        return reelRepository.findByBusinessIdIn(nearbyBusinesses.keySet())
                .stream()
                .map(reel -> {
                    BusinessDistance bd = nearbyBusinesses.get(reel.getBusinessId());
                    if (bd == null) {
                        return null;
                    }
                    return new NearbyReelDTO(
                            reel.getReelId(),
                            reel.getBusinessId(),
                            reel.getReelVideo(),
                            reel.getReelDescription(),
                            bd.distance(),
                            reel.getReelThumbnail(),
                            reel.getReelTitle());
                })
                .filter(Objects::nonNull)
                .sorted((a, b) -> Double.compare(a.getDistance(), b.getDistance()))
                .limit(safeLimit)
                .collect(Collectors.toList());
    }

    private record BusinessDistance(Business business, double distance) {}

    private Map<String, BusinessDistance> findNearbyBusinessMap(
            double latitude,
            double longitude,
            double safeRadius,
            boolean includeClosedHidden) {

        return findCandidateBusinesses(latitude, longitude, safeRadius)
                .stream()
                .filter(b -> b.getBusinessId() != null && b.getLatitude() != null && b.getLongitude() != null)
                .filter(b -> includeClosedHidden || !shouldHideProductsAndServices(b))
                .map(b -> new BusinessDistance(
                        b,
                        DistanceCalculator.calculateDistance(
                                latitude,
                                longitude,
                                b.getLatitude(),
                                b.getLongitude())))
                .filter(bd -> bd.distance() <= safeRadius)
                .collect(Collectors.toMap(
                        bd -> bd.business().getBusinessId(),
                        bd -> bd,
                        (a, b) -> a));
    }

    @Override
    public List<FeedItemDTO> getBlendedFeed(
            String userId,
            Double radiusKm,
            int limit) {

        Optional<Location> userLocation =
                locationService.getLocationsByUserId(userId)
                        .stream()
                        .findFirst();

        if (userLocation.isEmpty()
                || userLocation.get().getLatitude() == null
                || userLocation.get().getLongitude() == null) {

            return List.of();
        }

        Location location = userLocation.get();

        return getBlendedFeed(
                location.getLatitude(),
                location.getLongitude(),
                radiusKm,
                limit
        );
    }

    @Override
    public List<FeedItemDTO> getBlendedFeed(
            Double latitude,
            Double longitude,
            Double radiusKm,
            int limit) {

        double safeRadius = normalizeRadius(radiusKm);
        int safeLimit = normalizeLimit(limit);

        List<NearbyReelDTO> reels = findNearbyReels(latitude, longitude, safeRadius, safeLimit);
        List<NearbyProductDTO> products = findNearbyProducts(latitude, longitude, safeRadius, safeLimit);
        List<NearbyServiceDTO> services = findNearbyServices(latitude, longitude, safeRadius, safeLimit);

        Map<String, BusinessDistance> nearbyBusinesses =
                findNearbyBusinessMap(latitude, longitude, safeRadius, false);

        List<FeedItemDTO> blended = new java.util.ArrayList<>();

        for (NearbyReelDTO r : reels) {
            BusinessDistance bd = nearbyBusinesses.get(r.getBusinessId());
            String bizName = bd != null ? bd.business().getBusinessName() : null;
            String bizLogo = bd != null ? bd.business().getBusinessLogoUrl() : null;

            blended.add(FeedItemDTO.builder()
                    .feedItemId("REEL_" + r.getReelId())
                    .itemType("REEL")
                    .businessId(r.getBusinessId())
                    .businessName(bizName)
                    .businessLogoUrl(bizLogo)
                    .distanceKm(r.getDistance())
                    .createdAt(null)
                    .payload(r)
                    .build());
        }

        for (NearbyProductDTO p : products) {
            BusinessDistance bd = nearbyBusinesses.get(p.getBusinessId());
            String bizName = bd != null ? bd.business().getBusinessName() : null;
            String bizLogo = bd != null ? bd.business().getBusinessLogoUrl() : null;

            blended.add(FeedItemDTO.builder()
                    .feedItemId("PROD_" + p.getProductId())
                    .itemType("PRODUCT")
                    .businessId(p.getBusinessId())
                    .businessName(bizName)
                    .businessLogoUrl(bizLogo)
                    .distanceKm(p.getDistance())
                    .createdAt(null)
                    .payload(p)
                    .build());
        }

        for (NearbyServiceDTO s : services) {
            BusinessDistance bd = nearbyBusinesses.get(s.getBusinessId());
            String bizName = s.getBusinessName() != null ? s.getBusinessName() : (bd != null ? bd.business().getBusinessName() : null);
            String bizLogo = bd != null ? bd.business().getBusinessLogoUrl() : null;

            blended.add(FeedItemDTO.builder()
                    .feedItemId("SERV_" + s.getServiceId())
                    .itemType("SERVICE")
                    .businessId(s.getBusinessId())
                    .businessName(bizName)
                    .businessLogoUrl(bizLogo)
                    .distanceKm(s.getDistance())
                    .createdAt(null)
                    .payload(s)
                    .build());
        }

        // Include Daily Statuses from nearby businesses
        for (BusinessDistance bd : nearbyBusinesses.values()) {
            Business b = bd.business();
            boolean hasText = b.getDailyStatus() != null && !b.getDailyStatus().trim().isEmpty();
            boolean hasImg = b.getDailyStatusImageUrl() != null && !b.getDailyStatusImageUrl().trim().isEmpty();

            if (hasText || hasImg) {
                Map<String, Object> statusPayload = new java.util.HashMap<>();
                statusPayload.put("dailyStatus", b.getDailyStatus());
                statusPayload.put("dailyStatusText", b.getDailyStatus());
                statusPayload.put("dailyStatusImageUrl", b.getDailyStatusImageUrl());
                statusPayload.put("dailyStatusBgColor", b.getDailyStatusBgColor());
                statusPayload.put("dailyStatusTime", b.getDailyStatusTime() != null ? b.getDailyStatusTime().toString() : null);
                statusPayload.put("businessName", b.getBusinessName());
                statusPayload.put("businessLogoUrl", b.getBusinessLogoUrl());

                blended.add(FeedItemDTO.builder()
                        .feedItemId("STATUS_" + b.getBusinessId())
                        .itemType("DAILY_STATUS")
                        .businessId(b.getBusinessId())
                        .businessName(b.getBusinessName())
                        .businessLogoUrl(b.getBusinessLogoUrl())
                        .distanceKm(bd.distance())
                        .createdAt(b.getDailyStatusTime() != null ? b.getDailyStatusTime() : java.time.LocalDateTime.now())
                        .payload(statusPayload)
                        .build());
            }
        }

        // Sort by distance to keep strictly hyperlocal relevance
        blended.sort(java.util.Comparator.comparingDouble(a -> a.getDistanceKm() != null ? a.getDistanceKm() : 0.0));

        if (blended.size() > safeLimit) {
            return blended.subList(0, safeLimit);
        }
        return blended;
    }

    // =========================================================
    // CLOSED BUSINESS VISIBILITY
    // =========================================================

    private boolean shouldHideProductsAndServices(Business business) {
        return business.getBusinessStatus() == com.locato.enums.BusinessStatus.CLOSED
                && Boolean.TRUE.equals(business.getHideProductsWhenClosed());
    }

    // =========================================================
    // VALIDATION / NORMALIZATION
    // =========================================================

    private boolean isValidCoordinates(Double latitude, Double longitude) {
        return latitude != null
                && longitude != null
                && !Double.isNaN(latitude)
                && !Double.isNaN(longitude)
                && !Double.isInfinite(latitude)
                && !Double.isInfinite(longitude)
                && !(latitude == 0.0 && longitude == 0.0)
                && latitude >= -90
                && latitude <= 90
                && longitude >= -180
                && longitude <= 180;
    }

    private double normalizeRadius(Double radiusKm) {
        if (radiusKm == null || radiusKm <= 0) {
            return 1.0;
        }
        return Math.min(radiusKm, 9.0);
    }

    private int normalizeLimit(int limit) {
        if (limit <= 0) {
            return 20;
        }
        return Math.min(limit, 100);
    }
}
