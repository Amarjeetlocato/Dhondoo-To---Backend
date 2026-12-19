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

import java.time.LocalDateTime;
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
        LocalDateTime now = LocalDateTime.now();
        log.info("Running subscription expiry job for timestamp: {}", now);

        // Fetch subscriptions where status is ACTIVE and endDate is strictly before now
        List<Subscription> expiredSubs = subscriptionRepository.findByStatusAndEndDateBefore(SubscriptionStatus.ACTIVE, now);

        int expiredCount = 0;
        for (Subscription sub : expiredSubs) {
            sub.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(sub);

            // Emitting the event so that shop-service disables the subscription capability
            billingEventProducer.publishCapabilityDisabled(sub.getCustomerId(), "SUBSCRIPTION", sub.getId().toString());

            log.info("Expired subscription {} for customer {}", sub.getId(), sub.getCustomerId());
            expiredCount++;
        }

        log.info("Finished subscription expiry job. Expired {} subscriptions.", expiredCount);
    }
}
