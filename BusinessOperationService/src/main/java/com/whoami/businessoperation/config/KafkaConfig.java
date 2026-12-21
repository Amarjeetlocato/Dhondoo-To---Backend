package com.whoami.businessoperation.config;

// Trigger rebuild for SSL update

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConfig.class);

    @Bean
    public CommonErrorHandler errorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);

        // Retry 3 times with 1-second backoff before sending to DLQ (<topic>.DLT)
        FixedBackOff backOff = new FixedBackOff(1000L, 3L);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);

        errorHandler.setRetryListeners((record, ex, deliveryAttempt) ->
            log.warn("Retrying BusinessOperation Kafka message delivery. Attempt [{}] for topic [{}], partition [{}], offset [{}]. Reason: {}",
                    deliveryAttempt, record.topic(), record.partition(), record.offset(), ex.getMessage())
        );

        return errorHandler;
    }

    /**
     * Dedicated listener for Dead Letter Queue (.DLT) topic alerts in BusinessOperationService.
     */
    @KafkaListener(topics = "business-operation-events.DLT", groupId = "${spring.kafka.consumer.group-id:business-operation-dlq-group}")
    public void handleBusinessOperationDltMessage(ConsumerRecord<?, ?> record) {
        log.error("🚨 ALERT [BusinessOperation]: Message failed all retries and landed in DLQ! Topic: [{}], Partition: [{}], Offset: [{}], Key: [{}], Value: [{}]",
                record.topic(), record.partition(), record.offset(), record.key(), record.value());
    }
}
