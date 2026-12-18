package com.whoami.billing.scheduler;

import com.whoami.billing.domain.entity.Subscription;
import com.whoami.billing.domain.entity.SubscriptionStatus;
import com.whoami.billing.kafka.BillingEventProducer;
import com.whoami.billing.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriptionExpiryJob {

    private final SubscriptionRepository subscriptionRepository;
    private final BillingEventProducer billingEventProducer;

    // Run every hour
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void expireSubscriptions() {
        LocalDate today = LocalDate.now();
        log.info("Running subscription expiry job for date: {}", today);

        // We assume we want to expire anything where endDate is strictly before today
        // Or if you do it exact to the day, endDate < today
        // Since we use LocalDate, if endDate is 2026-12-18 and today is 2026-12-19, it should be expired.

        List<Subscription> activeSubs = subscriptionRepository.findByStatusAndNextBillingDateLessThanEqual(SubscriptionStatus.ACTIVE, today);

        int expiredCount = 0;
        for (Subscription sub : activeSubs) {
            if (sub.getEndDate() != null && sub.getEndDate().isBefore(today)) {
                sub.setStatus(SubscriptionStatus.EXPIRED);
                subscriptionRepository.save(sub);

                // Emitting the event so that shop-service disables the subscription capability
                billingEventProducer.publishCapabilityDisabled(sub.getCustomerId(), "SUBSCRIPTION", sub.getId().toString());
                
                log.info("Expired subscription {} for customer {}", sub.getId(), sub.getCustomerId());
                expiredCount++;
            }
        }

        log.info("Finished subscription expiry job. Expired {} subscriptions.", expiredCount);
    }
}
