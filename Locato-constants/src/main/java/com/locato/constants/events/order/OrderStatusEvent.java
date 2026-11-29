package com.locato.constants.events.order;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private UUID eventId;
    private OrderEventType eventType;
    private int eventVersion;
    private String source;
    private LocalDateTime occurredAt;
    private String correlationId;

    private String orderId;
    private String shortOrderId;

    private String customerId;
    private String customerPhone;

    private String businessId;
    private String businessOwnerId;
    private String businessName;
    private String businessLogo;

    private String previousStatus;
    private String currentStatus;
    private String fulfillmentType;

    private BigDecimal subtotal;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;

    private Integer itemCount;
    private String itemsSummary;

    private String deliveryAddress;
    private String deliveryPartner;
    private String trackingId;
    private String deliveryStatus;
    private String deliveryBoyName;
    private String deliveryBoyPhone;
    private String estimatedDeliveryTime;
}
