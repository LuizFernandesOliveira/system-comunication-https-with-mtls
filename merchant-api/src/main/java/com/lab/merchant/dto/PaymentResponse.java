package com.lab.merchant.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        String paymentId,
        String orderId,
        BigDecimal amount,
        String currency,
        String status,
        String gatewayPaymentId,
        Instant createdAt,
        Instant confirmedAt,
        String message
) {
}
