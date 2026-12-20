# 🚀 Kafka SSL/TLS Migration, Resilience & DLQ Architecture Guide

> **Scope:** Covers all 8 backend microservices (`Servicechat`, `BillingService`, `BusinessOperationService`, `Notification-Service`, `OrderService`, `shop-service`, `userRegistry`, `SuperUSer`) and all GitOps manifests (`Dhondoo-To---gitops`) across **Development** (`platform-dev`) and **Production** (`platform`) environments.
> **Date:** December 2026

---

## 📌 Executive Summary & Key Upgrades

We have upgraded the Kafka messaging infrastructure from **`SASL_PLAINTEXT` / `SCRAM-SHA-512`** to **`SSL / TLS Certificate-Based Authentication`**, and introduced global producer/consumer resilience patterns:

| Feature / Aspect | Previous State | New Upgraded State | Impact & Benefit |
| :--- | :--- | :--- | :--- |
| **Kafka Listener & Port** | `plain` listener on port `9092` | `tls` listener on port **`9093`** | Encrypted in-transit traffic across cluster nodes. |
| **Authentication Type** | `SCRAM-SHA-512` (Username / Password) | **`TLS` (Mutual TLS Client Certificates)** | Zero plain-text credentials stored or transmitted; hardware/K8s-level certificate security. |
| **Microservice Bootstrap** | `...:9092` with `SASL_PLAINTEXT` | **`...:9093` with `SECURITY_PROTOCOL=SSL`** | Eliminates SASL credential mismatch bugs and authentication exceptions. |
| **Producer Reliability** | Standard `send()` fire-and-forget | **`acks=all`, `retries=5`, `enable.idempotence=true`, `CompletableFuture` callbacks** | Guarantees zero message loss, deduplication, and offset logging. |
| **Consumer Error Handling** | Unhandled exceptions / Infinite loops | **`DefaultErrorHandler` (3 retries with 1s backoff) + `DeadLetterPublishingRecoverer`** | Failing messages auto-route to `<topic>.DLT` without blocking main queue. |
| **DLQ Monitoring** | None | **Dedicated `@KafkaListener` for `.DLT` topics** | Instant alert logging when poison messages land in DLQ. |
| **Smoke Testing** | Manual terminal consumer commands | **Automated `/api/*/kafka-smoke-test` Endpoints** | On-demand cluster & event pipeline health checks via Postman/cURL. |

---

## ⚙️ How the New Mechanism Works (Architecture Flow)

### 1. Certificate Flow in Kubernetes (Strimzi)
```
┌────────────────────────────────┐
│ Strimzi Kafka User Operator    │
│ (KafkaUser: dhondoo-services)  │
└───────────────┬────────────────┘
                │ Generates PKCS12 / PEM Certs (user.p12, ca.p12)
                ▼
┌────────────────────────────────┐
│ Kubernetes Secret              │
│ (secretName: dhondoo-services) │
└───────────────┬────────────────┘
                │ Mounted to Pods at /etc/kafka-certs/
                ▼
┌────────────────────────────────┐
│ Spring Boot Microservices      │
│ ssl.truststore.location=ca.p12 │
│ ssl.keystore.location=user.p12 │
└────────────────────────────────┘
```

1. **Automatic Certificate Provisioning:** Strimzi `KafkaUser` resource (`type: tls`) generates client certificates and keystores (`user.p12`) into Kubernetes secrets.
2. **Mounting Certificates:** Microservice pods mount the certificate secrets at `/etc/kafka-certs/`.
3. **SSL Binding:** Spring Boot `application.properties` connects using `SECURITY_PROTOCOL=SSL` with truststore and keystore locations.

---

### 2. Producer Callback & Delivery Guarantee
Every producer call now attaches a `CompletableFuture` callback:
```java
kafkaTemplate.send(topic, payload).whenComplete((result, ex) -> {
    if (ex == null) {
        log.info("Published to topic [{}] offset [{}] partition [{}]",
            topic, result.getRecordMetadata().offset(), result.getRecordMetadata().partition());
    } else {
        log.error("Failed to publish to topic [{}]: {}", topic, ex.getMessage(), ex);
    }
});
```

---

### 3. Consumer Retry & Dead Letter Queue (DLQ / `.DLT`) Flow
```
Incoming Event ──► Consumer Processing
                         │
                  (Fails? Retry 1, 2, 3 with 1s backoff)
                         │
                  (Still Fails after 3 retries?)
                         ▼
        DeadLetterPublishingRecoverer
                         │
                         ▼
             Routed to <topic>.DLT
                         │
                         ▼
        DLQ Alert Listener Logs 🚨 ALERT
```

---

## 🧪 Testing & Verification Guide

### 1. Automated Smoke Test Endpoints
Every microservice exposes a dedicated smoke test endpoint:
* **`Servicechat`**: `GET http://<host>:8085/api/chat/kafka-smoke-test`
* **`BillingService`**: `GET http://<host>:8089/api/billing/kafka-smoke-test`
* **`BusinessOperationService`**: `GET http://<host>:8090/api/business-operation/kafka-smoke-test`
* **`Notification-Service`**: `GET http://<host>:8087/api/notification/kafka-smoke-test`
* **`OrderService`**: `GET http://<host>:8086/api/order/kafka-smoke-test`
* **`shop-service`**: `GET http://<host>:8084/api/shop/kafka-smoke-test`
* **`userRegistry`**: `GET http://<host>:8080/api/user/kafka-smoke-test`
* **`SuperUSer`**: `GET http://<host>:8088/api/superuser/kafka-smoke-test`

#### Expected JSON Response:
```json
{
  "timestamp": "2026-12-20T23:45:00Z",
  "service": "Servicechat",
  "topic": "notification-topic",
  "status": "SUCCESS",
  "message": "Kafka smoke test event published successfully!"
}
```

---

### 2. Dead Letter Queue (DLQ) Test Procedure
1. Publish an invalid / malformed JSON message to any domain topic (e.g., `notification-topic`).
2. Observe pod logs:
   - Consumer logs 3 retry warnings with attempt numbers.
   - Message routes to `notification-topic.DLT`.
   - DLQ listener prints: `🚨 ALERT: Message failed all retries and landed in DLQ!`.
3. Main message queue remains unblocked and fully operational.

---

## 📁 File Changes Summary

### GitOps Repository (`Dhondoo-To---gitops`)
* `infrastructure/kafka/kafka.yaml`: Added TLS authentication on port `9093`.
* `infrastructure/kafka/kafka-user.yaml`: Changed `authentication.type` to `tls`.
* `environments/development/values/*.yaml` (All 8 services): Updated port `9093`, `SECURITY_PROTOCOL=SSL`, `SSL_TRUSTSTORE_TYPE=PKCS12`, `SSL_KEYSTORE_TYPE=PKCS12`.
* `environments/production/values/*.yaml` (All 8 services): Updated port `9093`, `SECURITY_PROTOCOL=SSL`, `SSL_TRUSTSTORE_TYPE=PKCS12`, `SSL_KEYSTORE_TYPE=PKCS12`.

### Backend Repository (`Dhondoo-To---Backend`)
* `*/src/main/resources/application.properties` (All 8 microservices): SSL properties, `acks=all`, `retries=5`, `enable.idempotence=true`, trusted packages `com.locato.*,com.whoami.*`.
* `*/src/main/java/.../config/KafkaConfig.java` (All 8 microservices): `DefaultErrorHandler` with 3 retries, `DeadLetterPublishingRecoverer`, `.DLT` alert listeners.
* `*/src/main/java/.../controller/KafkaSmokeTestController.java` (All 8 microservices): Smoke test endpoints.
* `NotificationProducerImpl.java`: `CompletableFuture` callback logging.
