# Module 00: Public API Smoke Test (`00-smoke-public`)

- **Collection File:** [00-smoke-public.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/00-smoke-public.postman_collection.json)
- **Execution Tier:** `01_Smoke` (Safe for both **Development** and **Production**)
- **Database Writes:** **Zero** (Read-only `GET` + `{}` validation probes + unauthenticated `401` gates)

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nbaseUrl, testLat, testLng,\ndiscovered* vars + fallbacks")]
    GW["API Gateway\n(JWT Filter + /s/ Rewrite)"]
    ShopSvc["shop-service"]
    BillSvc["BillingService"]
    AuthSvc["userRegistry"]
    Report["Test Output\n(Pass / Fail Report)"]

    S1["1. Health Gate (01.01 - 01.02)\nGET /public/health, /actuator/health"]
    S2["2. Public Lists & Auto-Discovery (01.03 - 01.07)\nGET /api/businesses, /shops, /products, /services, /reels"]
    S3["3. Nearby Geo-Search (01.08 - 01.11)\nGET /api/nearby/shops, /products, /services, /reels"]
    S4["4. Details, By-Business & Search (01.12 - 01.25)\n/{id}, /business/{id}, /access-state, /payment-methods, /comments, /search/query"]
    S5["5. Reviews & Stats (01.26 - 01.27)\nGET /api/reviews, /api/reviews/stats"]
    S6["6. QR Short Link & Public Storefront (01.28 - 01.33)\nGET /s/{slug}, /api/public/businesses/{slug}/*"]
    S7["7. Billing & Zero-Write Auth Probe (01.34 - 01.36)\nGET /api/billing/plans/active, POST /api/auth/register|login ({} -> 400)"]
    S8["8. Security Gates (01.37 - 01.40)\nNo JWT -> /api/orders, /notifications, /chat, /admin/shops -> 401"]

    Env -->|"baseUrl"| S1 --> GW -->|"UP"| Report
    S1 -->|"If UP"| S2 --> GW --> ShopSvc
    ShopSvc -->|"Save discoveredBusinessId, Slug,\nProductId, ServiceId, ReelId"| Env
    Env -->|"testLat, testLng"| S3 --> GW --> ShopSvc
    Env -->|"discovered* IDs"| S4 --> GW --> ShopSvc
    Env -->|"discoveredBusinessId"| S5 --> GW --> ShopSvc
    Env -->|"discoveredBusinessSlug"| S6 -->|"/s/ -> /api/public/businesses/"| GW --> ShopSvc
    S7 --> GW --> BillSvc
    S7 --> GW --> AuthSvc
    S8 -->|"Missing JWT -> 401"| GW
    ShopSvc --> Report
    BillSvc --> Report
    AuthSvc --> Report
    GW --> Report
```

## Coverage Matrix (40 Requests)

| Stage | Requests | Input Used | Variables Saved |
| :--- | :--- | :--- | :--- |
| Health | `01.01`–`01.02` | `baseUrl` | — |
| Discovery Lists | `01.03`–`01.07` | `baseUrl` | `discoveredBusinessId`, `discoveredBusinessSlug`, `discoveredProductId`, `discoveredServiceId`, `discoveredReelId`, `hasDiscovered*` |
| Nearby | `01.08`–`01.11` | `testLat`, `testLng` | Fallback `discoveredBusinessId` |
| Details & Search | `01.12`–`01.25` | `discovered*` IDs | — |
| Reviews | `01.26`–`01.27` | `discoveredBusinessId` | — |
| QR & Storefront | `01.28`–`01.33` | `discoveredBusinessSlug` | — |
| Billing & Auth Probe | `01.34`–`01.36` | `{}` empty JSON | — |
| Security Gates | `01.37`–`01.40` | No `Authorization` | Asserts `401` |
