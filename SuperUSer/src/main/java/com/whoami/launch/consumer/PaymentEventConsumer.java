package com.whoami.launch.consumer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.locato.constants.topics.KafkaTopics;
import com.locato.dto.PaymentEvent;
import com.whoami.launch.dto.BillingSummaryDTO;
import com.whoami.launch.service.KafkaEventPublisherService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final KafkaEventPublisherService eventPublisherService;
    private static final Map<String, PaymentEvent> PAYMENT_STORE = new ConcurrentHashMap<>();

    public static List<PaymentEvent> getRecordedPayments() {
        return new ArrayList<>(PAYMENT_STORE.values());
    }

    public static BillingSummaryDTO calculateBillingSummary() {
        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalRefunds = BigDecimal.ZERO;
        long successful = 0;
        long failed = 0;

        for (PaymentEvent p : PAYMENT_STORE.values()) {
            if ("SUCCESS".equalsIgnoreCase(p.getStatus())) {
                successful++;
                if (p.getAmount() != null) {
                    totalRevenue = totalRevenue.add(p.getAmount());
                }
            } else if ("REFUNDED".equalsIgnoreCase(p.getStatus())) {
                if (p.getAmount() != null) {
                    totalRefunds = totalRefunds.add(p.getAmount());
                }
            } else if ("FAILED".equalsIgnoreCase(p.getStatus())) {
                failed++;
            }
        }

        return BillingSummaryDTO.builder()
                .totalRevenue(totalRevenue)
                .totalRefunds(totalRefunds)
                .successfulTransactions(successful)
                .failedTransactions(failed)
                .activeSubscriptions((long) PAYMENT_STORE.size())
                .totalOrders((long) PAYMENT_STORE.size())
                .build();
    }

    @KafkaListener(
            topics = {"${KAFKA_TOPIC_PAYMENT_EVENTS:payment-events}", "${KAFKA_TOPIC_BILLING_EVENTS:billing-events}"},
            groupId = "superuser-group"
    )
    public void consumePaymentEvent(ConsumerRecord<String, Object> record) {
        Object value = record.value();
        log.info("SuperUser received payment/billing event: {}", value);

        if (value instanceof PaymentEvent payment) {
            log.info("Processing PaymentEvent -> ID: {}, Amount: {}, Status: {}, Business: {}",
                    payment.getPaymentId(), payment.getAmount(), payment.getStatus(), payment.getBusinessId());

            if (payment.getPaymentId() != null) {
                PAYMENT_STORE.put(payment.getPaymentId(), payment);
            }

            if ("SUCCESS".equalsIgnoreCase(payment.getStatus()) && payment.getUserId() != null) {
                eventPublisherService.sendNotification(
                        payment.getUserId(),
                        "Payment Successful",
                        "Your payment of " + payment.getCurrency() + " " + payment.getAmount() + " was successful.",
                        payment.getPaymentId(),
                        "PAYMENT",
                        "TRANSACTION",
                        "/account/orders"
                );
            }
        }
    }
}
