package com.lab.gateway.dto;

public record RegisterPaymentResponse(
        String gatewayPaymentId,
        String status,
        String message
) {
}
