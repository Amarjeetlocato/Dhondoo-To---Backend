# Module 03: Order & Cart Service (`03-order-service`)

- **Collection File:** [03-order-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/03-order-service.postman_collection.json)
- **Backend Controllers:** [CartController.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/OrderService/src/main/java/com/whoami/launch/order/cart/controller/CartController.java), [OrderController.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/OrderService/src/main/java/com/whoami/launch/order/orders/controller/OrderController.java), [AnalyticsController.java](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/OrderService/src/main/java/com/whoami/launch/order/cart/controller/AnalyticsController.java)
- **Gateway Route:** `/api/cart/**`, `/api/orders/**`, `/api/analytics/**` -> `lb://ORDERSERVICE`
- **Environment:** **Development ONLY**

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nuserToken, userId,\nregOrderBizId, regOrderProdId,\nregCartId, regOrderId")]
    GW["API Gateway\n(JWT Validated)"]
    Shop["shop-service"]
    Order["OrderService\n(Cart + Orders + Analytics)"]
    Report["Regression Report"]

    S0["0. Setup (03.00 - 03.02)\nLogin -> Create Temp Business & Product"]
    S1["1. Cart CRUD (03.03 - 03.06)\nAdd (no customerId -> 400) -> Add -> Get -> Update Qty"]
    S2["2. Orders Lifecycle (03.07 - 03.13)\nEstimate Delivery -> Place Order -> Customer Orders\n-> Order Detail -> Business Orders -> Status ACCEPTED -> Tracking"]
    S3["3. Analytics (03.14 - 03.15)\nGET /api/analytics/summary/{bizId} & /sales/{bizId}"]
    S4["4. Cleanup (03.16 - 03.18)\nClear Cart -> Delete Temp Product -> Delete Temp Business"]

    Env --> S0 --> GW --> Shop
    Shop -->|"Saves regOrderBizId, regOrderProdId"| Env
    Env -->|"userId, regOrderBizId, regOrderProdId"| S1 --> GW --> Order
    Order -->|"Saves regCartId"| Env
    Env -->|"userId, regOrderBizId"| S2 --> GW --> Order
    Order -->|"Saves regOrderId"| Env
    Env -->|"regOrderBizId"| S3 --> GW --> Order
    S3 --> S4 --> GW
    Order --> Report
```
