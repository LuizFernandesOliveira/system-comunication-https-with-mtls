package com.lab.gateway.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record WebhookConfirmationPayload(
        String gatewayPaymentId,
        String merchantPaymentId,
        String orderId,
        BigDecimal amount,
        String currency,
        String status,
        Instant confirmedAt
) {
}
