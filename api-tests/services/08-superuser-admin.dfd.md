# Module 08: SuperUSer Admin Service (`08-superuser-admin`)

- **Collection File:** [08-superuser-admin.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/08-superuser-admin.postman_collection.json)
- **Backend Controllers:** `AdminAuthController`, `DashboardController`, `AdminShopController`, `AdminUserController`, `AdminBillingController`, `AuditController`, `SecurityController`
- **Gateway Route:** `/admin/**`, `/api/admin/**` -> `lb://SuperUser`
- **Environment:** **Development ONLY**

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\ninternalApiKey, userToken,\nadminUsername, adminPassword,\nadminTotpCode, adminToken")]
    GW["API Gateway\n(JWT Admin Secret + /admin/**)"]
    Admin["SuperUSer\n(InternalApiKeyFilter + ROLE_ADMIN)"]
    Report["Regression Report"]

    A1["1. Negative & Security Boundary (08.01 - 08.02)\nInvalid Admin Login -> 4xx (No 500)\nCustomer userToken on /admin/businesses/list -> 401/403"]
    A2["2. Optional Admin Login (08.03)\nIf adminUsername + adminTotpCode provided -> Saves adminToken"]
    A3["3. Authenticated Admin Endpoints (08.04 - 08.11)\nDashboard Health/Stats -> Shops -> Businesses List -> Pending Verifications\n-> Users -> Billing Summary/Payments -> Audit -> Security Stats"]

    Env --> A1 --> GW --> Admin
    Env --> A2 --> GW --> Admin
    Admin -->|"adminToken"| Env
    Env -->|"Bearer adminToken + X-Internal-Api-Key"| A3 --> GW --> Admin
    Admin --> Report
```

## Notes
- **Optional Admin TOTP:** `08.01` and `08.02` always run. If `adminToken` (or `adminUsername` + `adminPassword` + `adminTotpCode`) is provided in `dev.postman_environment.json`, `08.03`–`08.11` verify all Admin endpoints; if not provided, they safely note that admin credentials are not configured rather than failing with 401.
- **Gateway ConfigMap Check:** `SecurityController` uses `/api/admin/security/**`. Verify your deployed Gateway ConfigMap includes `/api/admin/**` alongside `/admin/**` (matching [Gateway/application.properties](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/Gateway/src/main/resources/application.properties#L88)).
