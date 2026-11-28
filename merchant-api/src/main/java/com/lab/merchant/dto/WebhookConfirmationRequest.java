package com.lab.merchant.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload recebido do payment-gateway no webhook (chamada B → A via mTLS).
 */
public record WebhookConfirmationRequest(
        String gatewayPaymentId,
        String merchantPaymentId,
        String orderId,
        BigDecimal amount,
        String currency,
        String status,
        Instant confirmedAt
) {
}
