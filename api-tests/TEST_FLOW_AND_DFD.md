# Dhondoo API Testing Architecture — Parent-Child DFD & Guide

This test suite is organized just like **Maven's Parent `pom.xml` + Child Service `pom.xml`** pattern:
- **Each microservice has its own independent Postman JSON + DFD file** inside `api-tests/services/`, so it is small and easy to maintain.
- **One Parent Manifest + Master Collection (`suite-manifest.json` + `dhondoo-api-tests.postman_collection.json`)** aggregates and runs **all service JSONs in order** and outputs a consolidated report.

---

## 1. Parent-Child Architecture Map (Maven `pom.xml` Equivalent)

```mermaid
flowchart TD
    ParentManifest["Parent Manifest: suite-manifest.json\n(Equivalent to Root pom.xml <modules>)"]
    Sync["sync-master-collection.js\n(Merges all child JSONs -> Main JSON)"]
    MainJSON["Main JSON: dhondoo-api-tests.postman_collection.json\n(Imports into Postman GUI or runs all 176 tests)"]
    Runner["Master Runner: run-master.js\n(Runs all or 1 module + prints summary + HTML reports)"]

    subgraph Modules["Child Modules (api-tests/services/)"]
        M0["00-smoke-public\n(40 Public APIs - Dev & Prod)"]
        M1["01-user-registry\n(19 Auth & Account tests)"]
        M2["02-shop-service\n(38 Shop 12-Controller CRUD tests)"]
        M3["03-order-service\n(17 Cart, Order & Analytics tests)"]
        M4["04-billing-service\n(12 Plan, Payment, Invoice, Sub tests)"]
        M5["05-business-ops-service\n(11 Onboarding, Doc, Capability tests)"]
        M6["06-notification-service\n(11 Notif, Prefs, FCM, Audit tests)"]
        M7["07-chat-service\n(6 Chat Health, BizSync, Conv tests)"]
        M8["08-superuser-admin\n(9 Admin Auth, Dashboard, Security tests)"]
        M9["09-e2e-integration\n(13 Chained Cross-Service E2E + Cleanup)"]
    end

    ParentManifest --> Modules
    Modules --> Sync --> MainJSON
    ParentManifest --> Runner --> Modules
```

---

## 2. Master Execution Flow (DFD Level 0)

```mermaid
flowchart TD
    Start(["Start Test Run"]) --> SelectEnv{"Select Environment"}
    SelectEnv -->|"Production (api.dhondooto.com)"| ProdSmoke["Run 00-smoke-public ONLY (Read-Only)"]
    SelectEnv -->|"Development (dev-api.dhondooto.com)"| DevSmoke["Step 1: 00-smoke-public (40 Public APIs)"]

    ProdSmoke --> ProdOut(["Consolidated HTML & CLI Report"])

    DevSmoke --> Gate1{"Smoke Passed?"}
    Gate1 -->|"NO"| StopInfra(["STOP - Fix Gateway / Pod / DB First"])
    Gate1 -->|"YES"| RegFlow["Step 2: 02_Regression (Run Branches 01 -> 08 sequentially)"]

    RegFlow --> Gate2{"All 8 Services Passed?"}
    Gate2 -->|"NO"| StopReg(["STOP - Fix Broken Service Contract"])
    Gate2 -->|"YES"| IntFlow["Step 3: 09-e2e-integration (Cross-Service Journey + Cleanup)"]

    IntFlow --> Gate3{"E2E & Cleanup Passed?"}
    Gate3 -->|"NO"| StopInt(["STOP - Fix Cross-Service / DB Bug"])
    Gate3 -->|"YES"| Ready(["Ready to Promote Dev -> Production!"])
```

---

## 3. Child Module Registry (Each Service Has Its Own DFD & JSON)

| Order | Tier | Module ID / Alias | Child Collection JSON | Child DFD | Prod Allowed? |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **0** | `01_Smoke` | `00-smoke-public` (`smoke`) | [00-smoke-public.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/00-smoke-public.postman_collection.json) | [00-smoke-public.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/00-smoke-public.dfd.md) | **YES** |
| **1** | `02_Regression` | `01-user-registry` (`user-registry`) | [01-user-registry.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/01-user-registry.postman_collection.json) | [01-user-registry.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/01-user-registry.dfd.md) | NO |
| **2** | `02_Regression` | `02-shop-service` (`shop-service`) | [02-shop-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/02-shop-service.postman_collection.json) | [02-shop-service.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/02-shop-service.dfd.md) | NO |
| **3** | `02_Regression` | `03-order-service` (`order-service`) | [03-order-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/03-order-service.postman_collection.json) | [03-order-service.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/03-order-service.dfd.md) | NO |
| **4** | `02_Regression` | `04-billing-service` (`billing-service`) | [04-billing-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/04-billing-service.postman_collection.json) | [04-billing-service.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/04-billing-service.dfd.md) | NO |
| **5** | `02_Regression` | `05-business-ops-service` (`business-ops-service`) | [05-business-ops-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/05-business-ops-service.postman_collection.json) | [05-business-ops-service.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/05-business-ops-service.dfd.md) | NO |
| **6** | `02_Regression` | `06-notification-service` (`notification-service`) | [06-notification-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/06-notification-service.postman_collection.json) | [06-notification-service.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/06-notification-service.dfd.md) | NO |
| **7** | `02_Regression` | `07-chat-service` (`chat-service`) | [07-chat-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/07-chat-service.postman_collection.json) | [07-chat-service.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/07-chat-service.dfd.md) | NO |
| **8** | `02_Regression` | `08-superuser-admin` (`superuser-admin`) | [08-superuser-admin.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/08-superuser-admin.postman_collection.json) | [08-superuser-admin.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/08-superuser-admin.dfd.md) | NO |
| **9** | `03_Integration` | `09-e2e-integration` (`integration`) | [09-e2e-integration.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/09-e2e-integration.postman_collection.json) | [09-e2e-integration.dfd.md](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/09-e2e-integration.dfd.md) | NO |

---

## 4. How to Maintain & Run

### Editing a Single Service (Just Like Editing a Child `pom.xml`)
1. Edit the service's own file in `api-tests/services/<service>.postman_collection.json` and update its `<service>.dfd.md`.
2. Re-sync the Master Collection JSON in 1 second:
   ```bash
   node sync-master-collection.js
   ```

### Running Tests (3 Ways)

#### A. Master Runner / CLI (Runs All or Any Individual Service)
Install Newman once:
```bash
npm install -g newman newman-reporter-htmlextra
```

Run from `Dhondoo-To---Backend/api-tests`:
```powershell
# 1. Run ONLY Smoke (safe on Dev or Prod)
.\run-tests.ps1 -Env prod -Suite smoke
.\run-tests.ps1 -Env dev -Suite smoke

# 2. Run ONE individual service module on Dev
.\run-tests.ps1 -Env dev -Suite user-registry -UserEmail "test@example.com" -UserPassword "your_password"
.\run-tests.ps1 -Env dev -Suite shop-service -UserEmail "test@example.com" -UserPassword "your_password"

# 3. Run ALL Regression branches (01 -> 08) on Dev
.\run-tests.ps1 -Env dev -Suite regression -UserEmail "test@example.com" -UserPassword "your_password"

# 4. Run EVERYTHING (Smoke -> all 8 Regression branches -> Integration) + print consolidated table
.\run-tests.ps1 -Env dev -Suite all -UserEmail "test@example.com" -UserPassword "your_password"
```
*(On Linux/macOS/CI use `./run-tests.sh dev all` or `./run-tests.sh dev user-registry`.)*

Reports are saved to `api-tests/reports/`:
- Per-module HTML reports: `<env>-<module>-<timestamp>.html`
- Master summary JSON: `<env>-MASTER-SUMMARY-<timestamp>.json`

#### B. Visually in Postman GUI
1. Import **either**:
   - The **Main Collection** [dhondoo-api-tests.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/dhondoo-api-tests.postman_collection.json) to see and run all 176 tests in one place, **OR**
   - Any individual service JSON from `api-tests/services/` to work on just one service.
2. Import [dev.postman_environment.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/environments/dev.postman_environment.json) (or `prod.postman_environment.json` for Smoke only).
3. Set `userEmail` and `userPassword` (and optionally `adminUsername`, `adminPassword`, `adminTotpCode` or `adminToken`).
4. Click **Run collection**!

#### C. Automated in GitHub Actions
Go to **GitHub -> `Dhondoo-To---Backend` -> Actions -> `Dhondoo API Tests (Newman)` -> Run workflow**, choose `environment` (`dev` or `prod`) and `suite` (`smoke`, `regression`, `integration`, `all`).
