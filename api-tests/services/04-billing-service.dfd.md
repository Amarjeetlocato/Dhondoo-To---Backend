# Module 04: Billing Service (`04-billing-service`)

- **Collection File:** [04-billing-service.postman_collection.json](file:///C:/Users/abhi7/OneDrive/Desktop/AMar/dhondoo/Dhondoo-To---Backend/api-tests/services/04-billing-service.postman_collection.json)
- **Backend Controllers:** `BillingPlanController`, `BillingTransactionController`, `PaymentController`, `InvoiceController`, `SubscriptionController`, `RefundController`, `RecurringBillingController`
- **Gateway Route:** `/api/billing/**`, `/api/payments/**` -> `lb://BILLINGSERVICE`
- **Environment:** **Development ONLY**

## Data Flow Diagram (DFD)

```mermaid
flowchart TD
    Env[("Environment Memory\nuserToken, userId,\nregPlanId, regTxnId, regPaymentId,\nregInvoiceId, regSubId, regRefundId")]
    GW["API Gateway\n(JWT Validated)"]
    Bill["BillingService\n(Plans, Transactions, Payments, Invoices, Subscriptions, Refunds)"]
    Report["Regression Report"]

    B0["0. Login (04.00)"]
    B1["1. Billing Plans (04.01 - 04.04)\nCreate Plan -> Get By ID -> Get Active -> Deactivate"]
    B2["2. Billing Transaction (04.05 - 04.07)\nCreate Transaction -> Get By Idempotency -> Mark Paid"]
    B3["3. Payment & Invoice (04.08 - 04.12)\nCreate Payment -> Mark Success -> Create Invoice -> Get By Customer -> Cancel Invoice"]
    B4["4. Subscription & Refund (04.13 - 04.17)\nCreate Subscription -> Activate -> Pause -> Cancel -> Create Refund"]

    Env --> B0 --> GW --> Bill
    B1 -->|"regPlanId"| Env
    B2 -->|"regTxnId"| Env
    B3 -->|"regPaymentId, regInvoiceId"| Env
    B4 -->|"regSubId, regRefundId"| Env
    Bill --> Report
```
