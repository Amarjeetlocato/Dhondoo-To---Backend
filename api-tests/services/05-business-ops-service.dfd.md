# Module 05: Business Operation Service (`05-business-ops-service`)

- **Collection File:** [05-business-ops-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/05-business-ops-service.dfd.md)
- **Backend Controllers:** `BusinessApplicationController`, `BusinessDocumentController`, `BusinessVerificationController`, `BusinessCapabilityController`, `BusinessUpdateRequestController`, `BusinessAuditController`, `EnterpriseAppointmentController`
- **Gateway Route:** `/api/business-operations/**` -> `lb://BUSINESSOPERATIONSERVICE`
- **Environment:** **Development ONLY**

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nuserToken, userId, userEmail,\nregOpsBizId, regOpsAppId, regDocId,\nregVerifId, regUpdateReqId")]
    GW["API Gateway"]
    Shop["shop-service"]
    Ops["BusinessOperationService"]
    Report["Regression Report"]

    O0["0. Setup (05.00 - 05.01)\nLogin + Create Temp Business"]
    O1["1. Applications (05.02 - 05.05)\nCreate -> Get -> Update -> Submit"]
    O2["2. Documents (05.06 - 05.09)\nUpload -> Get -> Update Status -> Delete"]
    O3["3. Verifications, Capabilities & Audits (05.10 - 05.16)\nCreate Verif -> History -> Enable/Disable Capability -> UpdateReq -> AuditLogs -> Delete Verif"]
    O4["4. Cleanup (05.17)\nDelete Temp Business"]

    Env --> O0 --> GW --> Shop
    Shop -->|"regOpsBizId"| Env
    Env --> O1 --> GW --> Ops
    Ops -->|"regOpsAppId"| Env
    Env --> O2 --> GW --> Ops
    Env --> O3 --> GW --> Ops
    O3 --> O4 --> GW --> Shop
    Ops --> Report
```
