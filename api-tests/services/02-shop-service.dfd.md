# Module 02: Shop Service (`02-shop-service`)

- **Collection File:** [02-shop-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/02-shop-service.postman_collection.json)
- **Backend Package:** `shop-service` (12 REST Controllers)
- **Gateway Route:** `/api/businesses/**`, `/api/shops/**`, `/api/products/**`, `/api/services/**`, `/api/reels/**`, `/api/reviews/**`, `/api/users/**`, `/api/business-follow/**`, `/api/customer-profiles/**`, `/api/locations/**`, `/api/mobile/**` -> `lb://SHOP-SERVICE`
- **Environment:** **Development ONLY**

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nuserToken, userId, userEmail,\nregBusinessId, regProductId,\nregServiceId, regReelId,\nregCommentId, regReviewId,\nregLocationId, regCustomerId")]
    GW["API Gateway\n(JWT Validated)"]
    Shop["shop-service\n(12 Controllers + MySQL)"]
    Report["Regression Report"]

    C0["0. Ensure Auth (02.00)\nLogin if userToken missing"]
    C1["1. BusinessController (02.01 - 02.09)\nInvalid 400 -> 404 -> Create -> Read -> Update -> Status -> ChangeReq"]
    C2["2. ProductController (02.10 - 02.14)\nCreate -> Read -> Search -> Update -> Delete"]
    C3["3. ServiceController (02.15 - 02.19)\nCreate -> Read -> Search -> Update -> Delete"]
    C4["4. Reel, Like & Comment (02.20 - 02.29)\nReel Create/Read/Update -> Like Toggle/Count -> Comment CRUD -> Delete Reel"]
    C5["5. Review & Follower (02.30 - 02.36)\nReview CRUD -> Business Follow/Status/Unfollow"]
    C6["6. CustomerProfile, Location, Report, CrashLog (02.37 - 02.45)\nProfile Read/Name Update -> Location CRUD -> Report -> CrashLog"]
    C7["7. Cleanup (02.46)\nDELETE /api/businesses/{regBusinessId}"]

    Env --> C0 --> GW --> Shop
    C0 -->|"userToken, userId"| Env
    C1 -->|"Saves regBusinessId"| Env
    Env -->|"regBusinessId"| C2 --> Shop
    Env -->|"regBusinessId"| C3 --> Shop
    Env -->|"regBusinessId, userId"| C4 --> Shop
    Env -->|"regBusinessId, userId"| C5 --> Shop
    Env -->|"userId, userEmail"| C6 --> Shop
    C6 --> C7 --> Shop
    Shop --> Report
```

## Controller-by-Controller CRUD Matrix

| Controller | Create | Read | Update | Delete / Cleanup |
| :--- | :--- | :--- | :--- | :--- |
| `BusinessController` | `POST /api/businesses` | `/{id}`, `/user/{userId}`, `/access-state`, `/payment-methods`, `/search/query`, `404` | `PUT /{id}`, `PATCH /{id}/status`, `POST /{id}/change-request` | `DELETE /api/businesses/{regBusinessId}` |
| `ProductController` | `POST /api/products` | `/{id}`, `/business/{id}`, `/search/visibility/PUBLIC`, `/search/query` | `PUT /api/products/{regProductId}` | `DELETE /api/products/{regProductId}` |
| `ServiceController` | `POST /api/services` | `/{id}`, `/business/{id}`, `/search/query` | `PUT /api/services/{regServiceId}` | `DELETE /api/services/{regServiceId}` |
| `ReelController` | `POST /api/reels` | `/{id}`, `/business/{id}`, `/search/query` | `PUT /api/reels/{regReelId}` | `DELETE /api/reels/{regReelId}` |
| `ReelLikeController` | `POST /api/users/{userId}/reels/{id}/like` | `GET /likes/count`, `GET /liked` | Toggle via `POST /like` | — |
| `ReelCommentController` | `POST /api/users/{userId}/reels/comments` | `GET /api/reels/{id}/comments` | `PUT /comments/{commentId}` | `DELETE /comments/{commentId}` |
| `ReviewController` | `POST /api/users/{userId}/reviews` | `GET /api/reviews`, `/stats` | `PUT /reviews/{reviewId}` | `DELETE /reviews/{reviewId}` |
| `BusinessFollowerController` | `POST /api/businesses/{id}/follow` | `GET /api/businesses/{id}/follow` | — | `DELETE /api/businesses/{id}/follow` |
| `CustomerProfileController` | — | `GET /user/{userId}`, `/email/{email}` | `PUT /{customerId}` (Full Name update) | *(Keeps real user profile intact)* |
| `LocationController` | `POST /api/locations` | `GET /user/{userId}`, `/recent`, `/search/coordinates` | `PUT /api/locations/{locationId}` | `DELETE /api/locations/{locationId}` |
| `ReportController` & `CrashLogController` | `POST /api/users/{userId}/reports`, `POST /api/mobile/crash-report` | — | — | — |
