package com.whoami.launch.order.orders.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.locato.constants.events.EventSources;
import com.locato.constants.events.EventVersions;
import com.locato.constants.events.order.OrderEventType;
import com.locato.constants.events.order.OrderStatusEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.launch.order.cart.entity.Cart;
import com.whoami.launch.order.cart.repository.CartRepository;
import com.whoami.launch.order.enums.OrderStatus;
import com.whoami.launch.order.exception.BadRequestException;
import com.whoami.launch.order.exception.ResourceNotFoundException;
import com.whoami.launch.order.orders.dto.DispatchParcelRequest;
import com.whoami.launch.order.orders.dto.OrderItemResponse;
import com.whoami.launch.order.orders.dto.OrderResponse;
import com.whoami.launch.order.orders.dto.PlaceOrderRequest;
import com.whoami.launch.order.orders.dto.UpdateDeliveryLocationRequest;
import com.whoami.launch.order.orders.entity.Order;
import com.whoami.launch.order.orders.entity.OrderItem;
import com.whoami.launch.order.orders.entity.ProductSnapshot;
import com.whoami.launch.order.orders.repository.OrderItemRepository;
import com.whoami.launch.order.orders.repository.OrderRepository;
import com.whoami.launch.order.orders.repository.ProductSnapshotRepository;
import com.whoami.launch.order.enums.OrderCapability;
import com.whoami.launch.order.orders.service.OrderAccessService;
import com.whoami.launch.order.orders.service.OrderService;
import com.whoami.launch.order.delivery.DeliveryGatewayClient;
import com.whoami.launch.order.delivery.DeliveryGatewayFactory;
import com.whoami.launch.order.delivery.DispatchResult;
import com.whoami.launch.producer.OrderKafkaProducer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductSnapshotRepository productSnapshotRepository;
    private final OrderKafkaProducer orderKafkaProducer;
    private final DeliveryGatewayFactory deliveryGatewayFactory;
    private final OrderAccessService orderAccessService;

    @Value("${shop.service.url:http://localhost:8084}")
    private String shopServiceUrl;

    @Override
    @Transactional
    public List<OrderResponse> placeOrder(
            String customerId,
            PlaceOrderRequest request) {

        List<Cart> cartItems =
                cartRepository.findByCustomerId(customerId);

        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        Map<String, List<Cart>> grouped =
                cartItems.stream()
                        .collect(Collectors.groupingBy(
                                Cart::getBusinessId
                        ));

        List<OrderResponse> responses =
                new ArrayList<>();

        for (Map.Entry<String, List<Cart>> entry :
                grouped.entrySet()) {

            String businessId = entry.getKey();
            List<Cart> items = entry.getValue();

            // 1. Validate Business Capability & Free Limits for Order Placement
            orderAccessService.validateOrderCapability(businessId, OrderCapability.ORDER_PLACEMENT);

            // Validate Store Open Status & Accepting Orders setting in shop-service
            String bOwnerUserId = null;
            String bName = "Business";
            String bLogo = null;
            String bBanner = null;
            String bPhone = null;
            String bAddr = null;
            Double bLat = null;
            Double bLng = null;

            String[] shopUrls = {
                    shopServiceUrl + "/internal/businesses/" + businessId,
                    shopServiceUrl + "/api/businesses/" + businessId,
                    shopServiceUrl + "/api/businesses/public/" + businessId
            };

            for (String shopUrl : shopUrls) {
                try {
                    org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
                    org.springframework.http.ResponseEntity<java.util.Map> shopRes = restTemplate.getForEntity(shopUrl, java.util.Map.class);
                    if (shopRes.getStatusCode().is2xxSuccessful() && shopRes.getBody() != null) {
                        java.util.Map shopData = shopRes.getBody();
                        String status = (String) shopData.get("businessStatus");
                        if (status == null) status = (String) shopData.get("status");
                        Boolean acceptingOrders = (Boolean) shopData.get("acceptingOrders");

                        if ("CLOSED".equalsIgnoreCase(status) || "TEMPORARILY_CLOSED".equalsIgnoreCase(status) || "SUSPENDED".equalsIgnoreCase(status)) {
                            throw new BadRequestException("Store is currently CLOSED. Orders cannot be placed at this time.");
                        }
                        if (Boolean.FALSE.equals(acceptingOrders)) {
                            throw new BadRequestException("Store is currently NOT accepting orders.");
                        }

                        if (shopData.get("userId") != null) {
                            bOwnerUserId = shopData.get("userId").toString();
                        } else if (shopData.get("ownerUserId") != null) {
                            bOwnerUserId = shopData.get("ownerUserId").toString();
                        }
                        bName = (String) (shopData.get("businessName") != null ? shopData.get("businessName") : shopData.get("name"));
                        bLogo = (String) (shopData.get("logoUrl") != null ? shopData.get("logoUrl") : shopData.get("imageUrl"));
                        bBanner = (String) shopData.get("bannerUrl");
                        bPhone = (String) (shopData.get("mobileNumber") != null ? shopData.get("mobileNumber") : shopData.get("phone"));
                        bAddr = (String) shopData.get("address");
                        if (shopData.get("latitude") != null) bLat = ((Number) shopData.get("latitude")).doubleValue();
                        if (shopData.get("longitude") != null) bLng = ((Number) shopData.get("longitude")).doubleValue();

                        if (bOwnerUserId != null && !bOwnerUserId.isBlank()) {
                            break;
                        }
                    }
                } catch (BadRequestException e) {
                    throw e;
                } catch (Exception e) {
                    log.warn("Could not check store open status for businessId={} via {}: {}", businessId, shopUrl, e.getMessage());
                }
            }

            if (bOwnerUserId == null || bOwnerUserId.isBlank()) {
                bOwnerUserId = productSnapshotRepository.findFirstByBusinessId(businessId)
                        .map(ProductSnapshot::getUserId)
                        .orElse(null);
            }

            String orderId =
                    "ORDER_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

            Order order = new Order();

            order.setOrderId(orderId);
            order.setCustomerId(customerId);
            order.setBusinessId(businessId);
            order.setBusinessOwnerId(bOwnerUserId);
            order.setBusinessNameSnapshot(bName);
            order.setBusinessLogoSnapshot(bLogo);
            order.setBusinessBannerSnapshot(bBanner);
            order.setBusinessPhone(bPhone);
            order.setBusinessAddress(bAddr);
            order.setBusinessLat(bLat);
            order.setBusinessLng(bLng);
            order.setFulfillmentType(request.getFulfillmentType() != null ? request.getFulfillmentType() : "HOME_DELIVERY");
            order.setDeliveryFee(request.getDeliveryFee() != null ? request.getDeliveryFee() : BigDecimal.ZERO);
            order.setStatus(OrderStatus.REQUESTED);
            order.setCustomerNote(
                    request.getCustomerNote()
            );
            order.setDeliveryAddress(
                    request.getDeliveryAddress()
            );
            order.setCustomerLat(
                    request.getCustomerLat()
            );
            order.setCustomerLng(
                    request.getCustomerLng()
            );

            String cPhone = request.getCustomerPhone() != null ? request.getCustomerPhone().trim() : null;
            if (cPhone == null || cPhone.isBlank()) {
                try {
                    org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
                    String custUrl = shopServiceUrl + "/api/customer-profiles/" + customerId;
                    org.springframework.http.ResponseEntity<java.util.Map> custRes = restTemplate.getForEntity(custUrl, java.util.Map.class);
                    if (custRes.getStatusCode().is2xxSuccessful() && custRes.getBody() != null) {
                        java.util.Map custData = custRes.getBody();
                        if (custData.get("mobileNumber") != null) {
                            cPhone = custData.get("mobileNumber").toString();
                        } else if (custData.get("phone") != null) {
                            cPhone = custData.get("phone").toString();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            order.setCustomerPhone(cPhone);

            List<OrderItem> orderItems =
                    new ArrayList<>();

            BigDecimal subtotal =
                    BigDecimal.ZERO;

            for (Cart cart : items) {

                OrderItem orderItem =
                        new OrderItem();

                orderItem.setOrderId(orderId);
                orderItem.setProductId(
                        cart.getProductId()
                );
                orderItem.setProductNameSnapshot(
                        cart.getProductNameSnapshot()
                );
                orderItem.setImageSnapshot(
                        cart.getImageSnapshot()
                );
                orderItem.setPriceSnapshot(
                        cart.getPriceSnapshot()
                );
                orderItem.setQuantity(
                        cart.getQuantity()
                );

                orderItem.setTotalPrice(
                        cart.getPriceSnapshot()
                                .multiply(
                                        BigDecimal.valueOf(
                                                cart.getQuantity()
                                        )
                                )
                );

                subtotal =
                        subtotal.add(
                                orderItem.getTotalPrice()
                        );

                orderItems.add(orderItem);
            }

            order.setSubtotal(subtotal);

            Order savedOrder =
                    orderRepository.save(order);

            orderItemRepository.saveAll(orderItems);

            orderAccessService.recordSuccessfulOrder(businessId);

            publishOrderLifecycleEvent(
                    savedOrder,
                    orderItems,
                    OrderEventType.ORDER_CREATED,
                    null
            );

            responses.add(
                    toResponse(
                            savedOrder,
                            orderItems
                    )
            );
        }

        cartRepository.deleteByCustomerId(customerId);

        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrders(
            String customerId) {

        return orderRepository
                .findByCustomerId(customerId)
                .stream()
                .map(order ->
                        toResponse(
                                order,
                                orderItemRepository
                                        .findByOrderId(
                                                order.getOrderId()
                                        )
                        )
                )
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getBusinessOrders(
            String businessId) {

        return orderRepository
                .findByBusinessId(businessId)
                .stream()
                .map(order ->
                        toResponse(
                                order,
                                orderItemRepository
                                        .findByOrderId(
                                                order.getOrderId()
                                        )
                        )
                )
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderDetails(
            String orderId,
            String currentCustomerId,
            String currentBusinessId) {

        Order order =
                orderRepository
                        .findByOrderId(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order not found"
                                )
                        );

        return toResponse(
                order,
                orderItemRepository
                        .findByOrderId(
                                order.getOrderId()
                        )
        );
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(
            String orderId,
            OrderStatus newStatus,
            String businessId) {

        Order order =
                orderRepository
                        .findByOrderId(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order not found"
                                )
                        );

        String previousStatus = order.getStatus() != null ? order.getStatus().name() : null;
        order.setStatus(newStatus);

        Order updated =
                orderRepository.save(order);

        List<OrderItem> items =
                orderItemRepository.findByOrderId(updated.getOrderId());

        publishOrderLifecycleEvent(
                updated,
                items,
                mapStatusToEventType(newStatus),
                previousStatus
        );

        return toResponse(
                updated,
                items
        );
    }

    private OrderEventType mapStatusToEventType(OrderStatus status) {
        if (status == null) {
            return OrderEventType.ORDER_CREATED;
        }
        return switch (status) {
            case REQUESTED -> OrderEventType.ORDER_CREATED;
            case ACCEPTED -> OrderEventType.ORDER_ACCEPTED;
            case PAYMENT_CONFIRMED -> OrderEventType.ORDER_PAYMENT_CONFIRMED;
            case PREPARING -> OrderEventType.ORDER_PREPARING;
            case READY -> OrderEventType.ORDER_READY;
            case DISPATCHED -> OrderEventType.ORDER_DISPATCHED;
            case OUT_FOR_DELIVERY -> OrderEventType.ORDER_OUT_FOR_DELIVERY;
            case DELIVERED -> OrderEventType.ORDER_DELIVERED;
            case REJECTED -> OrderEventType.ORDER_REJECTED;
            case CANCELLED -> OrderEventType.ORDER_CANCELLED;
        };
    }

    private String resolveBusinessOwnerId(Order order) {
        if (order.getBusinessOwnerId() != null && !order.getBusinessOwnerId().isBlank()) {
            return order.getBusinessOwnerId();
        }
        String ownerId = null;
        try {
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            String shopUrl = shopServiceUrl + "/internal/businesses/" + order.getBusinessId();
            org.springframework.http.ResponseEntity<java.util.Map> shopRes = restTemplate.getForEntity(shopUrl, java.util.Map.class);
            if (shopRes.getStatusCode().is2xxSuccessful() && shopRes.getBody() != null) {
                java.util.Map shopData = shopRes.getBody();
                if (shopData.get("userId") != null) {
                    ownerId = shopData.get("userId").toString();
                }
                if ((order.getBusinessNameSnapshot() == null || order.getBusinessNameSnapshot().isBlank() || "Business".equals(order.getBusinessNameSnapshot()))
                        && shopData.get("businessName") != null) {
                    order.setBusinessNameSnapshot(shopData.get("businessName").toString());
                }
            }
        } catch (Exception e) {
            log.debug("Could not resolve business owner from shop-service for businessId={}: {}", order.getBusinessId(), e.getMessage());
        }

        if (ownerId == null || ownerId.isBlank()) {
            ownerId = productSnapshotRepository.findFirstByBusinessId(order.getBusinessId())
                    .map(ProductSnapshot::getUserId)
                    .orElse(null);
        }

        if (ownerId != null && !ownerId.isBlank()) {
            order.setBusinessOwnerId(ownerId);
            try {
                orderRepository.save(order);
            } catch (Exception ignored) {
            }
        }
        return ownerId;
    }

    private void publishOrderLifecycleEvent(
            Order order,
            List<OrderItem> items,
            OrderEventType eventType,
            String previousStatus) {

        try {
            String ownerId = resolveBusinessOwnerId(order);
            String fullOrderId = order.getOrderId() != null ? order.getOrderId() : "";
            String shortId = fullOrderId.length() > 6
                    ? fullOrderId.substring(fullOrderId.length() - 6).toUpperCase()
                    : fullOrderId.toUpperCase();

            BigDecimal subtotal = order.getSubtotal() != null ? order.getSubtotal() : BigDecimal.ZERO;
            BigDecimal deliveryFee = order.getDeliveryFee() != null ? order.getDeliveryFee() : BigDecimal.ZERO;
            BigDecimal totalAmount = subtotal.add(deliveryFee);

            int itemCount = 0;
            String itemsSummary = "Order items";
            if (items != null && !items.isEmpty()) {
                itemCount = items.stream()
                        .mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 1)
                        .sum();
                itemsSummary = items.stream()
                        .limit(3)
                        .map(i -> (i.getQuantity() != null ? i.getQuantity() : 1) + "x "
                                + (i.getProductNameSnapshot() != null ? i.getProductNameSnapshot() : "Item"))
                        .collect(Collectors.joining(", "));
                if (items.size() > 3) {
                    itemsSummary += " +" + (items.size() - 3) + " more";
                }
            }

            OrderStatusEvent event = OrderStatusEvent.builder()
                    .eventId(UUID.randomUUID())
                    .eventType(eventType)
                    .eventVersion(EventVersions.V1)
                    .source(EventSources.ORDER_SERVICE)
                    .occurredAt(LocalDateTime.now())
                    .correlationId(fullOrderId)
                    .orderId(fullOrderId)
                    .shortOrderId(shortId)
                    .customerId(order.getCustomerId())
                    .customerPhone(order.getCustomerPhone())
                    .businessId(order.getBusinessId())
                    .businessOwnerId(ownerId)
                    .businessName(order.getBusinessNameSnapshot() != null ? order.getBusinessNameSnapshot() : "Shop")
                    .businessLogo(order.getBusinessLogoSnapshot())
                    .previousStatus(previousStatus)
                    .currentStatus(order.getStatus() != null ? order.getStatus().name() : null)
                    .fulfillmentType(order.getFulfillmentType() != null ? order.getFulfillmentType() : "HOME_DELIVERY")
                    .subtotal(subtotal)
                    .deliveryFee(deliveryFee)
                    .totalAmount(totalAmount)
                    .itemCount(itemCount)
                    .itemsSummary(itemsSummary)
                    .deliveryAddress(order.getDeliveryAddress())
                    .deliveryPartner(order.getDeliveryPartner())
                    .trackingId(order.getTrackingId())
                    .deliveryStatus(order.getDeliveryStatus())
                    .deliveryBoyName(order.getDeliveryBoyName())
                    .deliveryBoyPhone(order.getDeliveryBoyPhone())
                    .estimatedDeliveryTime(order.getEstimatedDeliveryTime())
                    .build();

            orderKafkaProducer.publish(KafkaTopics.ORDER_EVENTS, event);
            log.info("Published OrderStatusEvent type={} orderId={} customerId={} ownerId={}",
                    eventType, fullOrderId, order.getCustomerId(), ownerId);
        } catch (Exception e) {
            log.warn("Could not publish OrderStatusEvent for orderId={}: {}", order.getOrderId(), e.getMessage());
        }
    }

    private OrderResponse toResponse(
            Order order,
            List<OrderItem> items) {

        OrderResponse response =
                new OrderResponse();

        response.setOrderId(
                order.getOrderId()
        );

        response.setCustomerId(
                order.getCustomerId()
        );

        response.setCustomerPhone(
                order.getCustomerPhone()
        );

        response.setBusinessId(
                order.getBusinessId()
        );

        response.setBusinessOwnerId(
                order.getBusinessOwnerId()
        );

        response.setSellerUserId(
                order.getBusinessOwnerId()
        );

        response.setBusinessName(
                order.getBusinessNameSnapshot()
        );

        response.setBusinessLogo(
                order.getBusinessLogoSnapshot()
        );

        response.setBusinessBanner(
                order.getBusinessBannerSnapshot()
        );

        response.setBusinessPhone(
                order.getBusinessPhone()
        );

        response.setBusinessAddress(
                order.getBusinessAddress()
        );

        response.setBusinessLat(
                order.getBusinessLat()
        );

        response.setBusinessLng(
                order.getBusinessLng()
        );

        response.setCustomerLat(
                order.getCustomerLat()
        );

        response.setCustomerLng(
                order.getCustomerLng()
        );

        response.setFulfillmentType(
                order.getFulfillmentType()
        );

        response.setDeliveryFee(
                order.getDeliveryFee()
        );

        response.setStatus(
                order.getStatus()
        );

        response.setSubtotal(
                order.getSubtotal()
        );

        response.setCustomerNote(
                order.getCustomerNote()
        );

        response.setDeliveryAddress(
                order.getDeliveryAddress()
        );

        response.setDeliveryPartner(order.getDeliveryPartner());
        response.setTrackingId(order.getTrackingId());
        response.setDeliveryStatus(order.getDeliveryStatus());
        response.setDeliveryBoyName(order.getDeliveryBoyName());
        response.setDeliveryBoyPhone(order.getDeliveryBoyPhone());
        response.setDeliveryBoyLat(order.getDeliveryBoyLat());
        response.setDeliveryBoyLng(order.getDeliveryBoyLng());
        response.setEstimatedDeliveryTime(order.getEstimatedDeliveryTime());
        response.setDispatchApiUrl(order.getDispatchApiUrl());

        response.setCreatedAt(
                order.getCreatedAt()
        );

        response.setUpdatedAt(
                order.getUpdatedAt()
        );

        List<OrderItemResponse> itemResponses =
                items.stream()
                        .map(this::toItemResponse)
                        .toList();

        response.setItems(itemResponses);

        return response;
    }

    private OrderItemResponse toItemResponse(
            OrderItem item) {

        OrderItemResponse response =
                new OrderItemResponse();

        response.setProductId(
                item.getProductId()
        );

        response.setProductNameSnapshot(
                item.getProductNameSnapshot()
        );

        response.setImageSnapshot(
                item.getImageSnapshot()
        );

        response.setPriceSnapshot(
                item.getPriceSnapshot()
        );

        response.setQuantity(
                item.getQuantity()
        );

        response.setTotalPrice(
                item.getTotalPrice()
        );

        return response;
    }

    @Override
    @Transactional
    public OrderResponse dispatchParcel(
            String orderId,
            String businessId,
            DispatchParcelRequest request) {

        validateBusinessSubscriptionForDelivery(businessId);

        Order order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (!order.getBusinessId().equals(businessId)) {
            throw new BadRequestException("Order does not belong to this business");
        }

        DeliveryGatewayClient gateway = deliveryGatewayFactory.getGateway(request.getDeliveryPartner());
        DispatchResult dispatchResult = gateway.dispatchParcel(order, request);

        String previousStatus = order.getStatus() != null ? order.getStatus().name() : null;

        order.setDeliveryPartner(dispatchResult.getDeliveryPartner());
        order.setTrackingId(dispatchResult.getTrackingId());
        order.setDeliveryStatus("DISPATCHED");
        order.setDeliveryBoyName(dispatchResult.getDeliveryBoyName());
        order.setDeliveryBoyPhone(dispatchResult.getDeliveryBoyPhone());
        order.setDeliveryBoyLat(dispatchResult.getStartLat());
        order.setDeliveryBoyLng(dispatchResult.getStartLng());
        order.setEstimatedDeliveryTime(dispatchResult.getEstimatedDeliveryTime());
        order.setDispatchApiUrl(request.getDeliveryWebsiteApiUrl());
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);

        Order saved = orderRepository.save(order);
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);

        publishOrderLifecycleEvent(
                saved,
                items,
                OrderEventType.ORDER_OUT_FOR_DELIVERY,
                previousStatus
        );

        return toResponse(saved, items);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getTracking(String orderId) {
        Order order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        return toResponse(order, items);
    }

    @Override
    @Transactional
    public OrderResponse updateDeliveryLocation(
            String orderId,
            UpdateDeliveryLocationRequest request) {

        Order order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        String previousStatus = order.getStatus() != null ? order.getStatus().name() : null;
        String previousDeliveryStatus = order.getDeliveryStatus();
        boolean statusUpdated = false;

        if (request.getLatitude() != null) order.setDeliveryBoyLat(request.getLatitude());
        if (request.getLongitude() != null) order.setDeliveryBoyLng(request.getLongitude());
        if (request.getDeliveryStatus() != null && !request.getDeliveryStatus().isBlank()) {
            if (!request.getDeliveryStatus().equalsIgnoreCase(previousDeliveryStatus)) {
                statusUpdated = true;
            }
            order.setDeliveryStatus(request.getDeliveryStatus());
            if ("DELIVERED".equalsIgnoreCase(request.getDeliveryStatus())) {
                order.setStatus(OrderStatus.DELIVERED);
            }
        }

        Order saved = orderRepository.save(order);
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);

        if (saved.getStatus() == OrderStatus.DELIVERED && !OrderStatus.DELIVERED.name().equals(previousStatus)) {
            publishOrderLifecycleEvent(saved, items, OrderEventType.ORDER_DELIVERED, previousStatus);
        } else if (statusUpdated) {
            publishOrderLifecycleEvent(saved, items, OrderEventType.ORDER_OUT_FOR_DELIVERY, previousStatus);
        }

        return toResponse(saved, items);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderDetails(
            String orderId,
            String businessId,
            com.whoami.launch.order.orders.dto.UpdateOrderDetailsRequest request) {

        Order order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (request.getCustomerName() != null && !request.getCustomerName().isBlank()) {
            String trimmedName = request.getCustomerName().trim();
            String existingNote = order.getCustomerNote();
            if (existingNote == null || existingNote.isBlank()) {
                order.setCustomerNote("Name: " + trimmedName);
            } else {
                List<String> lines = new ArrayList<>();
                boolean replaced = false;
                for (String line : existingNote.split("\n")) {
                    if (line.startsWith("Name:")) {
                        lines.add("Name: " + trimmedName);
                        replaced = true;
                    } else if (!line.isBlank()) {
                        lines.add(line);
                    }
                }
                if (!replaced) {
                    lines.add(0, "Name: " + trimmedName);
                }
                order.setCustomerNote(String.join("\n", lines));
            }
        }
        if (request.getCustomerPhone() != null && !request.getCustomerPhone().isBlank()) {
            order.setCustomerPhone(request.getCustomerPhone().trim());
        }
        if (request.getDeliveryAddress() != null) {
            String addr = request.getDeliveryAddress().trim();
            order.setDeliveryAddress(addr.isEmpty() ? null : addr);
        }
        if (request.getDeliveryFee() != null) {
            order.setDeliveryFee(request.getDeliveryFee().max(BigDecimal.ZERO));
        }

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            List<OrderItem> newItems = new ArrayList<>();
            BigDecimal calculatedSubtotal = BigDecimal.ZERO;

            for (com.whoami.launch.order.orders.dto.UpdateOrderDetailsRequest.OrderItemUpdateDto itemDto : request.getItems()) {
                String itemName = itemDto.getProductNameSnapshot() != null
                        ? itemDto.getProductNameSnapshot().trim()
                        : "";
                if (itemName.isEmpty()) {
                    throw new BadRequestException("Every receipt item must have a name");
                }
                BigDecimal unitPrice = itemDto.getPriceSnapshot();
                if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Every receipt item must have a valid price greater than 0");
                }
                int qty = (itemDto.getQuantity() != null && itemDto.getQuantity() > 0) ? itemDto.getQuantity() : 1;

                OrderItem item = new OrderItem();
                item.setOrderId(orderId);
                item.setProductId(
                        (itemDto.getProductId() != null && !itemDto.getProductId().isBlank())
                                ? itemDto.getProductId().trim()
                                : "MANUAL_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase()
                );
                item.setProductNameSnapshot(itemName);
                item.setImageSnapshot(itemDto.getImageSnapshot());
                item.setPriceSnapshot(unitPrice);
                item.setQuantity(qty);

                BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(qty));
                item.setTotalPrice(itemTotal);
                calculatedSubtotal = calculatedSubtotal.add(itemTotal);

                newItems.add(item);
            }

            orderItemRepository.deleteByOrderId(orderId);
            orderItemRepository.saveAll(newItems);
            order.setSubtotal(calculatedSubtotal);
        }

        Order saved = orderRepository.save(order);
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);

        publishOrderLifecycleEvent(
                saved,
                items,
                OrderEventType.ORDER_DETAILS_UPDATED,
                saved.getStatus() != null ? saved.getStatus().name() : null
        );

        return toResponse(saved, items);
    }

    @Override
    @Transactional
    public OrderResponse createManualReceiptOrder(
            String businessId,
            com.whoami.launch.order.orders.dto.CreateReceiptOrderRequest request) {

        String targetBusinessId = (businessId != null && !businessId.isBlank())
                ? businessId.trim()
                : (request.getBusinessId() != null ? request.getBusinessId().trim() : "");

        if (targetBusinessId.isEmpty()) {
            throw new BadRequestException("Shop/businessId is required to create a receipt");
        }

        // Validate Business Capability & Free Limits for Receipt Creation
        orderAccessService.validateOrderCapability(targetBusinessId, OrderCapability.RECEIPT_CREATION);

        String customerName = request.getCustomerName() != null ? request.getCustomerName().trim() : "";
        String customerPhone = request.getCustomerPhone() != null ? request.getCustomerPhone().trim() : "";
        if (customerName.isEmpty()) {
            throw new BadRequestException("Customer name is required");
        }
        if (customerPhone.isEmpty()) {
            throw new BadRequestException("Customer phone number is required");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BadRequestException("At least one item is required");
        }

        String bOwnerUserId = null;
        String bName = cleanOptional(request.getBusinessName());
        String bLogo = cleanOptional(request.getBusinessLogo());
        String bBanner = cleanOptional(request.getBusinessBanner());
        String bPhone = cleanOptional(request.getBusinessPhone());
        String bAddr = cleanOptional(request.getBusinessAddress());
        Double bLat = null;
        Double bLng = null;

        try {
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            String shopUrl = shopServiceUrl + "/internal/businesses/" + targetBusinessId;
            org.springframework.http.ResponseEntity<java.util.Map> shopRes = restTemplate.getForEntity(shopUrl, java.util.Map.class);
            if (shopRes.getStatusCode().is2xxSuccessful() && shopRes.getBody() != null) {
                java.util.Map shopData = shopRes.getBody();
                if (shopData.get("userId") != null) {
                    bOwnerUserId = shopData.get("userId").toString();
                }
                String resolvedName = cleanOptional(
                        shopData.get("businessName") != null ? shopData.get("businessName").toString()
                                : (shopData.get("name") != null ? shopData.get("name").toString() : null)
                );
                String resolvedLogo = cleanOptional(
                        shopData.get("logoUrl") != null ? shopData.get("logoUrl").toString()
                                : (shopData.get("imageUrl") != null ? shopData.get("imageUrl").toString() : null)
                );
                String resolvedBanner = cleanOptional(shopData.get("bannerUrl") != null ? shopData.get("bannerUrl").toString() : null);
                String resolvedPhone = cleanOptional(
                        shopData.get("mobileNumber") != null ? shopData.get("mobileNumber").toString()
                                : (shopData.get("phone") != null ? shopData.get("phone").toString() : null)
                );
                String resolvedAddr = cleanOptional(shopData.get("address") != null ? shopData.get("address").toString() : null);

                if (resolvedName != null) bName = resolvedName;
                if (resolvedLogo != null) bLogo = resolvedLogo;
                if (resolvedBanner != null) bBanner = resolvedBanner;
                if (resolvedPhone != null) bPhone = resolvedPhone;
                if (resolvedAddr != null) bAddr = resolvedAddr;
                if (shopData.get("latitude") != null) bLat = ((Number) shopData.get("latitude")).doubleValue();
                if (shopData.get("longitude") != null) bLng = ((Number) shopData.get("longitude")).doubleValue();
            }
        } catch (Exception e) {
            log.warn("Could not fetch shop details for manual receipt businessId={}: {}", targetBusinessId, e.getMessage());
        }

        if (bOwnerUserId == null || bOwnerUserId.isBlank()) {
            bOwnerUserId = productSnapshotRepository.findFirstByBusinessId(targetBusinessId)
                    .map(ProductSnapshot::getUserId)
                    .orElse(null);
        }

        String sanitizedPhone = customerPhone.replaceAll("[^0-9A-Za-z]", "");
        String resolvedCustomerId = cleanOptional(request.getCustomerId());
        if (resolvedCustomerId == null) {
            resolvedCustomerId = !sanitizedPhone.isEmpty()
                    ? "WALKIN_" + sanitizedPhone
                    : "WALKIN_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        }

        String orderId = "ORDER_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        StringBuilder noteBuilder = new StringBuilder("Name: ").append(customerName);
        String extraNote = cleanOptional(request.getNote());
        if (extraNote != null) {
            noteBuilder.append("\nNote: ").append(extraNote);
        }

        String fulfillmentType = cleanOptional(request.getFulfillmentType());
        if (fulfillmentType == null) {
            fulfillmentType = "COUNTER_PICKUP";
        }

        OrderStatus orderStatus = request.getStatus() != null ? request.getStatus() : OrderStatus.DELIVERED;
        BigDecimal deliveryFee = request.getDeliveryFee() != null ? request.getDeliveryFee().max(BigDecimal.ZERO) : BigDecimal.ZERO;

        Order order = new Order();
        order.setOrderId(orderId);
        order.setCustomerId(resolvedCustomerId);
        order.setCustomerPhone(customerPhone);
        order.setBusinessId(targetBusinessId);
        order.setBusinessOwnerId(bOwnerUserId);
        order.setBusinessNameSnapshot(bName);
        order.setBusinessLogoSnapshot(bLogo);
        order.setBusinessBannerSnapshot(bBanner);
        order.setBusinessPhone(bPhone);
        order.setBusinessAddress(bAddr);
        order.setBusinessLat(bLat);
        order.setBusinessLng(bLng);
        order.setFulfillmentType(fulfillmentType);
        order.setDeliveryFee(deliveryFee);
        order.setStatus(orderStatus);
        order.setCustomerNote(noteBuilder.toString());
        order.setDeliveryAddress(cleanOptional(request.getDeliveryAddress()));

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (com.whoami.launch.order.orders.dto.CreateReceiptOrderRequest.ReceiptItemDto itemDto : request.getItems()) {
            String itemName = itemDto.getProductNameSnapshot() != null ? itemDto.getProductNameSnapshot().trim() : "";
            if (itemName.isEmpty()) {
                throw new BadRequestException("Every item must have a name");
            }
            BigDecimal price = itemDto.getPriceSnapshot();
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Every item must have a price greater than 0");
            }
            int qty = (itemDto.getQuantity() != null && itemDto.getQuantity() > 0) ? itemDto.getQuantity() : 1;

            OrderItem item = new OrderItem();
            item.setOrderId(orderId);
            item.setProductId(
                    cleanOptional(itemDto.getProductId()) != null
                            ? itemDto.getProductId().trim()
                            : "MANUAL_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase()
            );
            item.setProductNameSnapshot(itemName);
            item.setImageSnapshot(cleanOptional(itemDto.getImageSnapshot()));
            item.setPriceSnapshot(price);
            item.setQuantity(qty);

            BigDecimal itemTotal = price.multiply(BigDecimal.valueOf(qty));
            item.setTotalPrice(itemTotal);
            subtotal = subtotal.add(itemTotal);

            orderItems.add(item);
        }

        order.setSubtotal(subtotal);

        Order savedOrder = orderRepository.save(order);
        orderItemRepository.saveAll(orderItems);

        orderAccessService.recordSuccessfulReceipt(targetBusinessId);

        publishOrderLifecycleEvent(
                savedOrder,
                orderItems,
                OrderEventType.ORDER_CREATED,
                null
        );

        return toResponse(savedOrder, orderItems);
    }

    private String cleanOptional(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed) || "undefined".equalsIgnoreCase(trimmed)) {
            return null;
        }
        return trimmed;
    }

    private void validateBusinessSubscriptionForDelivery(String businessId) {
        if (businessId == null || businessId.isBlank()) {
            return;
        }
        try {
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            String url = shopServiceUrl + "/internal/businesses/" + businessId + "/access-state";
            org.springframework.http.ResponseEntity<java.util.Map> response = restTemplate.getForEntity(url, java.util.Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Boolean active = (Boolean) response.getBody().get("subscriptionActive");
                if (Boolean.FALSE.equals(active)) {
                    log.info("Subscription note for businessId={}: inactive subscription (sandbox dispatch active)", businessId);
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public com.whoami.launch.order.orders.dto.DeliveryEstimateResponse estimateDeliveryFee(
            com.whoami.launch.order.orders.dto.DeliveryEstimateRequest request) {

        double storeLat = 28.6139;
        double storeLng = 77.2090;

        String sId = request.getShopId() != null && !request.getShopId().isBlank() 
                ? request.getShopId() : request.getBusinessId();

        if (sId != null && !sId.isBlank()) {
            try {
                org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
                String shopUrl = shopServiceUrl + "/internal/businesses/" + sId;
                org.springframework.http.ResponseEntity<java.util.Map> shopRes = restTemplate.getForEntity(shopUrl, java.util.Map.class);
                if (shopRes.getStatusCode().is2xxSuccessful() && shopRes.getBody() != null) {
                    java.util.Map shopData = shopRes.getBody();
                    if (shopData.get("latitude") != null && shopData.get("longitude") != null) {
                        storeLat = ((Number) shopData.get("latitude")).doubleValue();
                        storeLng = ((Number) shopData.get("longitude")).doubleValue();
                    }
                }
            } catch (Exception ignored) {}
        }

        double customerLat = request.getCustomerLat() != null ? request.getCustomerLat() : 28.6273;
        double customerLng = request.getCustomerLng() != null ? request.getCustomerLng() : 77.3725;

        // Calculate Haversine distance in KM
        double earthRadius = 6371; // km
        double dLat = Math.toRadians(customerLat - storeLat);
        double dLng = Math.toRadians(customerLng - storeLng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(storeLat)) * Math.cos(Math.toRadians(customerLat)) *
                Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double distanceKm = Math.round((earthRadius * c) * 10.0) / 10.0;
        if (distanceKm < 0.5) distanceKm = 1.0;
        if (distanceKm > 20.0) distanceKm = 3.5;

        // Base fee = ₹35 + ₹10/km
        BigDecimal fee = BigDecimal.valueOf(Math.round((35.0 + (distanceKm * 10.0)) * 100.0) / 100.0);
        int etaMin = 15 + (int)(distanceKm * 2);
        int etaMax = 25 + (int)(distanceKm * 2);
        String etaStr = etaMin + "-" + etaMax + " mins";

        return com.whoami.launch.order.orders.dto.DeliveryEstimateResponse.builder()
                .deliveryFee(fee)
                .estimatedTime(etaStr)
                .deliveryPartner("CUSTOM_WEBSITE")
                .distanceKm(distanceKm)
                .build();
    }
}