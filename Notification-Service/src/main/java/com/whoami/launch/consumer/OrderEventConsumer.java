package com.whoami.launch.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.locato.constants.events.order.OrderStatusEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.launch.service.NotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${KAFKA_TOPIC_ORDER_EVENTS:order-events}",
            groupId = "notification-group"
    )
    public void consumeOrderEvent(ConsumerRecord<String, Object> record) {
        Object payload = record.value();
        if (payload == null) {
            return;
        }

        log.info("OrderEventConsumer received payload: {}", payload.getClass().getSimpleName());

        try {
            OrderStatusEvent event = null;
            if (payload instanceof OrderStatusEvent ose) {
                event = ose;
            } else if (payload instanceof String jsonStr) {
                event = objectMapper.readValue(jsonStr, OrderStatusEvent.class);
            } else if (payload instanceof java.util.Map<?, ?>) {
                event = objectMapper.convertValue(payload, OrderStatusEvent.class);
            } else {
                event = objectMapper.convertValue(payload, OrderStatusEvent.class);
            }

            if (event != null) {
                notificationService.handleOrderStatusEvent(event);
            }
        } catch (Exception e) {
            log.error("Failed to process OrderStatusEvent in Notification-Service: {}", e.getMessage(), e);
        }
    }
}
