# Module 09: Cross-Service End-to-End Integration (`09-e2e-integration`)

- **Collection File:** [09-e2e-integration.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/09-e2e-integration.postman_collection.json)
- **Execution Tier:** `03_Integration` (**Development ONLY**)
- **Services Chained:** `userRegistry` -> `shop-service` -> `OrderService` -> `BusinessOperationService` -> `SuperUSer` Security Gate -> Cleanup

## Data Flow Diagram (DFD)

```mermaid
sequenceDiagram
    autonumber
    participant T as Test Runner (Postman / Newman)
    participant E as Environment Memory
    participant GW as Gateway (/api/* & /admin/*)
    participant U as userRegistry
    participant S as shop-service
    participant O as OrderService
    participant B as BusinessOperationService

    Note over T,E: Phase 1 - Authentication
    T->>GW: POST /api/auth/login (userEmail, userPassword)
    GW->>U: Route to USERREGISTRY
    U-->>T: 200 OK { jwtToken, refreshToken, userId }
    T->>E: Save userToken, userRefreshToken, userId

    Note over T,E: Phase 2 - Merchant Setup
    T->>GW: POST /api/businesses (Bearer userToken)
    GW->>S: Route to SHOP-SERVICE
    S-->>T: 200 OK { businessId }
    T->>E: Save e2eBusinessId

    T->>GW: GET /api/businesses/{{e2eBusinessId}}/access-state
    S-->>T: 200 OK
    T->>GW: POST /api/products (e2eBusinessId)
    S-->>T: 200 OK { productId }
    T->>E: Save e2eProductId

    Note over T,E: Phase 3 - Customer Cart & Order
    T->>GW: POST /api/cart/add (e2eBusinessId, e2eProductId)
    GW->>O: Route to ORDERSERVICE
    O-->>T: 200 OK { cartId }
    T->>GW: GET /api/cart -> Assert item present
    T->>GW: POST /api/orders/place
    O-->>T: 200 OK [ { orderId } ]
    T->>E: Save e2eOrderId
    T->>GW: GET /api/orders/{{e2eOrderId}}

    Note over T,E: Phase 4 - Onboarding & Security Boundary
    T->>GW: POST /api/business-operations/applications (e2eBusinessId)
    GW->>B: Route to BUSINESSOPERATIONSERVICE
    B-->>T: 201 Created { applicationId }
    T->>GW: GET /admin/businesses/list (Customer JWT -> 401/403)

    Note over T,E: Phase 5 - Cleanup
    T->>GW: DELETE product, business, cart
```
