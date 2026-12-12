# Module 01: Auth & User Registry Service (`01-user-registry`)

- **Collection File:** [01-user-registry.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/01-user-registry.postman_collection.json)
- **Backend Controller:** [AuthController.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/userRegistry/src/main/java/com/whoami/launch/controller/AuthController.java)
- **Gateway Route:** `/api/auth/**` -> `lb://USERREGISTRY`
- **Environment:** **Development ONLY** (blocked on Production)

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nuserEmail, userPassword,\nuserToken, userRefreshToken, userId,\ntempGoogleEmail, tempGoogleToken")]
    GW["API Gateway\n(/api/auth/**)"]
    Auth["userRegistry\n(AuthController + MySQL + Email/OTP)"]
    Report["Regression Report"]

    subgraph P1["1. Register & OTP Validation (01.01 - 01.03)"]
        R1["01.01 POST /register ({} -> 400)\n01.02 POST /register (new temp email -> 201)\n01.03 POST /verify-otp (wrong OTP -> 400/401)"]
    end

    subgraph P2["2. Login, Me & Token Refresh (01.04 - 01.11)"]
        R2["01.04 POST /login (blank -> 400)\n01.05 POST /login (wrong pass -> 401)\n01.06 POST /login (valid userEmail -> 200)\n01.07 GET /me & 01.08 GET /home -> 200\n01.09 GET /{userId} -> 200 & 01.10 fake -> 404\n01.11 POST /refresh -> 200"]
    end

    subgraph P3["3. Google Auth, Password Reset, Email Change & Delete (01.12 - 01.19)"]
        R3["01.12 POST /google (creates disposable user -> 200)\n01.13 POST /forgot-password (tempGoogleEmail -> 200)\n01.14 POST /verify-reset-otp (wrong OTP -> 400/401)\n01.15 POST /update-password (unverified guard -> 400/401)\n01.16 PUT /change-email (tempGoogleToken -> 200)\n01.17 POST /google (re-login new email -> fresh token)\n01.18 DELETE /me (deletes disposable user -> 200)\n01.19 POST /google (deleted user blocked -> 401/400)"]
    end

    Env -->|"reg_unverified_*"| P1 --> GW --> Auth
    Env -->|"userEmail, userPassword"| P2 --> GW --> Auth
    Auth -->|"Saves userToken, userRefreshToken, userId"| Env
    Env -->|"tempGoogleEmail, tempGoogleToken"| P3 --> GW --> Auth
    Auth -->|"Saves/Rotates tempGoogleToken & Deletes Temp User"| Env
    Auth --> Report
```

## Notes & Safety Design
1. **Main Test Account Safety:** Email change (`PUT /api/auth/change-email`), password reset probes, and account deletion (`DELETE /api/auth/me`) run **only against a disposable test user** created via `POST /api/auth/google`, never on your primary `userEmail` account.
2. **Re-login Before Delete:** After `PUT /api/auth/change-email`, `01.17` obtains a fresh JWT with the updated email subject so `01.18 DELETE /api/auth/me` cleanly deletes the updated record.
3. **Name Change Location:** [AuthController.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/userRegistry/src/main/java/com/whoami/launch/controller/AuthController.java) does not update user names; full-name updates are tested in `02-shop-service` (`PUT /api/customer-profiles/{customerId}`).
