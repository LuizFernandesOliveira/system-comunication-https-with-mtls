package com.lab.merchant.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreatePaymentRequest(
        @NotBlank(message = "orderId é obrigatório")
        String orderId,

        @NotNull(message = "amount é obrigatório")
        @DecimalMin(value = "0.01", message = "amount deve ser maior que zero")
        BigDecimal amount,

        @NotBlank(message = "currency é obrigatório")
        String currency,

        @NotBlank(message = "customerEmail é obrigatório")
        String customerEmail
) {
}
