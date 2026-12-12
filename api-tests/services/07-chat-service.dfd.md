# Module 07: Chat Service (`07-chat-service`)

- **Collection File:** [07-chat-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/07-chat-service.postman_collection.json)
- **Backend Controllers:** `MessageController`, `ConversationController`, `BusinessChatController`
- **Gateway Route:** `/api/chat/**` -> `lb://SERVICECHAT`
- **Environment:** **Development ONLY**

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nuserToken, userId, regChatBizId")]
    GW["API Gateway\n(JWT Validated)"]
    Chat["Servicechat\n(Conversations + Messages + Business Sync)"]
    Report["Regression Report"]

    C0["0. Login (07.00)"]
    C1["1. Health & Business Sync (07.01 - 07.03)\nGET /api/chat/health -> POST /api/chat/businesses -> GET /api/chat/businesses/{id}"]
    C2["2. Conversations & Messages (07.04 - 07.07)\nPOST /api/chat/messages -> GET /conversations -> GET /users/{userId}/conversations"]

    Env --> C0 --> GW --> Chat
    C1 -->|"regChatBizId"| Env
    Env --> C2 --> GW --> Chat
    Chat --> Report
```
