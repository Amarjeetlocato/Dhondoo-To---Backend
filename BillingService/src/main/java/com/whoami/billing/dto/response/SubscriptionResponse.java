package com.whoami.billing.dto.response;

import com.whoami.billing.domain.entity.PaymentGateway;
import com.whoami.billing.domain.entity.SubscriptionStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionResponse {

    private UUID id;

    private String customerId;

    private UUID planId;

    private PaymentGateway gateway;

    private String gatewaySubscriptionId;

    private SubscriptionStatus status;

    private LocalDateTime startDate;

    private LocalDateTime nextBillingDate;

    private LocalDateTime endDate;

    private Long remainingSeconds;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}