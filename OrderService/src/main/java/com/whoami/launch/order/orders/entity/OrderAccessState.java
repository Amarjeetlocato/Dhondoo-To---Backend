package com.whoami.launch.order.orders.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "order_access_state",
        indexes = {
                @Index(name = "idx_order_access_business", columnList = "business_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderAccessState {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_id", nullable = false, unique = true, length = 64)
    private String businessId;

    @Column(name = "verified", nullable = false)
    private boolean verified;

    @Column(name = "subscription_active", nullable = false)
    private boolean subscriptionActive;

    @Builder.Default
    @Column(name = "free_orders_count", nullable = false)
    private int freeOrdersCount = 0;

    @Builder.Default
    @Column(name = "order_limit_exceeded", nullable = false)
    private boolean orderLimitExceeded = false;

    @Builder.Default
    @Column(name = "free_receipts_count", nullable = false)
    private int freeReceiptsCount = 0;

    @Builder.Default
    @Column(name = "receipt_limit_exceeded", nullable = false)
    private boolean receiptLimitExceeded = false;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public int getFreeOrdersCount() {
        return freeOrdersCount;
    }

    public void setFreeOrdersCount(int freeOrdersCount) {
        this.freeOrdersCount = freeOrdersCount;
    }

    public boolean isOrderLimitExceeded() {
        return orderLimitExceeded;
    }

    public void setOrderLimitExceeded(boolean orderLimitExceeded) {
        this.orderLimitExceeded = orderLimitExceeded;
    }

    public int getFreeReceiptsCount() {
        return freeReceiptsCount;
    }

    public void setFreeReceiptsCount(int freeReceiptsCount) {
        this.freeReceiptsCount = freeReceiptsCount;
    }

    public boolean isReceiptLimitExceeded() {
        return receiptLimitExceeded;
    }

    public void setReceiptLimitExceeded(boolean receiptLimitExceeded) {
        this.receiptLimitExceeded = receiptLimitExceeded;
    }

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
