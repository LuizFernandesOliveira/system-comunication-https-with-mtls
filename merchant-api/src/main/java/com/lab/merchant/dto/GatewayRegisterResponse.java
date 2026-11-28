package com.lab.merchant.dto;

public record GatewayRegisterResponse(
        String gatewayPaymentId,
        String status,
        String message
) {
}
