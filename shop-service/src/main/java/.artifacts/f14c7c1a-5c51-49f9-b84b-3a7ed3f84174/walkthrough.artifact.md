# Walkthrough - Unified Hyperlocal Blended Feed Feature

Implemented a unified hyperlocal discovery feed that solves content scarcity and feed monotony by blending nearby **Reels**, **Products**, and **Services** into a single feed without expanding beyond the strict local radius (<= 9 km).

## Changes Made

### 1. DTO
- **[FeedItemDTO.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/shop-service/src/main/java/com/whoami/launch/dto/FeedItemDTO.java)**: Created polymorphic wrapper DTO with `feedItemId`, `itemType` (`REEL`, `PRODUCT`, `SERVICE`), `businessId`, `businessName`, `businessLogoUrl`, `distanceKm`, and type-specific `payload`.

### 2. Service Layer
- **[NearbyService.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/shop-service/src/main/java/com/whoami/launch/service/NearbyService.java)**: Added `getBlendedFeed(...)` method signature.
- **[NearbyServiceImpl.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/shop-service/src/main/java/com/whoami/launch/service/impl/NearbyServiceImpl.java)**: Implemented `getBlendedFeed(...)` to query nearby reels, products, and services, wrap them into `FeedItemDTO` items, and sort/blend them by distance.

### 3. Controller
- **[NearbyController.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/shop-service/src/main/java/com/whoami/launch/controller/NearbyController.java)**: Added `GET /api/nearby/feed` endpoint.
