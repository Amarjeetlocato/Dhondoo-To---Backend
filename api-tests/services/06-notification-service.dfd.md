# Module 06: Notification Service (`06-notification-service`)

- **Collection File:** [06-notification-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/06-notification-service.postman_collection.json)
- **Backend Controllers:** `NotificationController`, `NotificationPreferencesController`, `DeviceTokenController`, `ActivityLogController`
- **Gateway Route:** `/api/notifications/**`, `/api/preferences/**`, `/api/device-tokens/**`, `/api/activity-logs/**` -> `lb://NOTIFICATION-SERVICE`
- **Environment:** **Development ONLY**

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nuserToken, userId,\nregNotifId, regDeviceTokenId")]
    GW["API Gateway\n(JWT Validated)"]
    Notif["Notification-Service\n(Notifications + Preferences + DeviceTokens + ActivityLogs)"]
    Report["Regression Report"]

    N0["0. Login (06.00)"]
    N1["1. Notifications CRUD (06.01 - 06.06)\nCreate -> Get User/Unread/Count -> Mark Read -> Delete"]
    N2["2. Preferences (06.07 - 06.09)\nGet Preferences -> Update -> Check Type -> Reset"]
    N3["3. Device Tokens & Activity Logs (06.10 - 06.14)\nRegister FCM Token -> List -> Deactivate -> Remove -> Activity Logs"]

    Env --> N0 --> GW --> Notif
    N1 -->|"regNotifId"| Env
    N2 --> GW --> Notif
    N3 -->|"regDeviceTokenId"| Env
    Notif --> Report
```
