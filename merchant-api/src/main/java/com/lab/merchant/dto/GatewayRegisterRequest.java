package com.lab.merchant.dto;

import java.math.BigDecimal;

/**
 * Payload enviado pelo merchant-api ao payment-gateway (chamada A → B via mTLS).
 */
public record GatewayRegisterRequest(
        String merchantPaymentId,
        String orderId,
        BigDecimal amount,
        String currency,
        String customerEmail,
        String webhookUrl
) {
}
