package com.locato.constants.topics;

public final class KafkaTopics {

    private KafkaTopics() {
    }

    private static String getTopic(String envVar, String defaultTopic) {
        String val = System.getenv(envVar);
        if (val != null && !val.isBlank()) {
            return val;
        }
        val = System.getProperty(envVar);
        if (val != null && !val.isBlank()) {
            return val;
        }
        return defaultTopic;
    }

    // =========================
    // IDENTITY / USER DOMAIN
    // =========================

    public static final String USER_EVENTS =
            getTopic("KAFKA_TOPIC_USER_EVENTS", "user-events");

    public static final String CUSTOMER_EVENTS =
            getTopic("KAFKA_TOPIC_CUSTOMER_EVENTS", "customer-events");

    public static final String LOCATION_EVENTS =
            getTopic("KAFKA_TOPIC_LOCATION_EVENTS", "location-events");


    // =========================
    // BUSINESS DOMAIN
    // =========================

    public static final String BUSINESS_EVENTS =
            getTopic("KAFKA_TOPIC_BUSINESS_EVENTS", "business-events");

    public static final String SHOP_EVENTS =
            getTopic("KAFKA_TOPIC_SHOP_EVENTS", "shop-events");

    public static final String PRODUCT_EVENTS =
            getTopic("KAFKA_TOPIC_PRODUCT_EVENTS", "product-events");

    public static final String SERVICE_EVENTS =
            getTopic("KAFKA_TOPIC_SERVICE_EVENTS", "service-events");

    public static final String REEL_EVENTS =
            getTopic("KAFKA_TOPIC_REEL_EVENTS", "reel-events");


    // =========================
    // ORDER DOMAIN
    // =========================

    public static final String ORDER_EVENTS =
            getTopic("KAFKA_TOPIC_ORDER_EVENTS", "order-events");


    // =========================
    // CHAT DOMAIN
    // =========================

    public static final String CHAT_EVENTS =
            getTopic("KAFKA_TOPIC_CHAT_EVENTS", "chat-events");


    // =========================
    // NOTIFICATION DOMAIN
    // =========================

    public static final String NOTIFICATION_EVENTS =
            getTopic("KAFKA_TOPIC_NOTIFICATION_EVENTS", "notification-events");

    public static final String NOTIFICATION_TOPIC =
            getTopic("KAFKA_TOPIC_NOTIFICATION_TOPIC", "notification-topic");


    // =========================
    // BILLING DOMAIN
    // =========================

    public static final String BILLING_EVENTS =
            getTopic("KAFKA_TOPIC_BILLING_EVENTS", "billing-events");

    public static final String PAYMENT_EVENTS =
            getTopic("KAFKA_TOPIC_PAYMENT_EVENTS", "payment-events");


    // =========================
    // BUSINESS OPERATION DOMAIN
    // =========================

    public static final String BUSINESS_OPERATION_EVENTS =
            getTopic("KAFKA_TOPIC_BUSINESS_OPERATION_EVENTS", "business-operation-events");


    // =========================
    // DEVICE TOKEN DOMAIN
    // =========================

    public static final String DEVICE_TOKEN_EVENTS =
            getTopic("KAFKA_TOPIC_DEVICE_TOKEN_EVENTS", "device-token-events");


    // =========================
    // FOLLOW DOMAIN
    // =========================

    public static final String FOLLOW_EVENTS =
            getTopic("KAFKA_TOPIC_FOLLOW_EVENTS", "follow-events");
}
