package com.whoami.billing.dto.request;

import com.whoami.billing.domain.entity.PaymentGateway;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePaymentRequest {

    @NotBlank
    private String planType;

    @NotBlank
    private String customerId;

    @NotNull
    private PaymentGateway gateway;

    private String currency;

    @Size(max = 50)
    private String paymentMethod;
}