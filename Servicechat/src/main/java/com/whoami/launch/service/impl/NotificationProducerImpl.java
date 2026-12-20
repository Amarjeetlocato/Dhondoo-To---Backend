package com.whoami.launch.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import com.locato.constants.events.chat.ChatNotificationEvent;
import com.whoami.launch.service.NotificationProducer;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationProducerImpl
        implements NotificationProducer {

    private static final Logger log = LoggerFactory.getLogger(NotificationProducerImpl.class);

    private static final String NOTIFICATION_TOPIC =
            "notification-topic";

    private final KafkaTemplate<
            String,
            ChatNotificationEvent> kafkaTemplate;

    @Override
    public void sendNotification(
            ChatNotificationEvent event) {

        log.info("Publishing ChatNotificationEvent to topic [{}]: {}", NOTIFICATION_TOPIC, event);

        kafkaTemplate.send(NOTIFICATION_TOPIC, event)
                .whenComplete((SendResult<String, ChatNotificationEvent> result, Throwable ex) -> {
                    if (ex == null) {
                        log.info("Successfully published ChatNotificationEvent to topic [{}] at offset [{}] partition [{}]",
                                NOTIFICATION_TOPIC,
                                result.getRecordMetadata().offset(),
                                result.getRecordMetadata().partition());
                    } else {
                        log.error("FAILED to publish ChatNotificationEvent to topic [{}]: {}",
                                NOTIFICATION_TOPIC, ex.getMessage(), ex);
                    }
                });
    }
}