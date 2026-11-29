package com.whoami.launch.order.orders.dto;

import com.whoami.launch.order.enums.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReceiptOrderRequest {

    @NotBlank(message = "businessId is required")
    private String businessId;

    @NotBlank(message = "customerName is required")
    private String customerName;

    @NotBlank(message = "customerPhone is required")
    private String customerPhone;

    private String customerId;

    private String fulfillmentType;

    private String deliveryAddress;

    @DecimalMin(value = "0.0", message = "deliveryFee cannot be negative")
    private BigDecimal deliveryFee;

    private OrderStatus status;

    private String note;

    // Optional real shopkeeper profile fields used only if shop-service lookup is unavailable
    private String businessName;
    private String businessLogo;
    private String businessBanner;
    private String businessPhone;
    private String businessAddress;

    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<ReceiptItemDto> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReceiptItemDto {
        private String productId;

        @NotBlank(message = "Item name is required")
        private String productNameSnapshot;

        private String imageSnapshot;

        @NotNull(message = "Item price is required")
        @DecimalMin(value = "0.01", message = "Item price must be greater than 0")
        private BigDecimal priceSnapshot;

        @NotNull(message = "Item quantity is required")
        @Min(value = 1, message = "Item quantity must be at least 1")
        private Integer quantity;
    }
}
