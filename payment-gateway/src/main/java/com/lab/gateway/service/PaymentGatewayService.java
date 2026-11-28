package com.lab.gateway.service;

import com.lab.gateway.dto.RegisterPaymentRequest;
import com.lab.gateway.dto.RegisterPaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PaymentGatewayService {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayService.class);

    private final PaymentConfirmationScheduler confirmationScheduler;
    private final Map<String, RegisteredPayment> payments = new ConcurrentHashMap<>();

    public PaymentGatewayService(PaymentConfirmationScheduler confirmationScheduler) {
        this.confirmationScheduler = confirmationScheduler;
    }

    public RegisterPaymentResponse register(RegisterPaymentRequest request) {
        String gatewayPaymentId = "gw_" + UUID.randomUUID().toString().substring(0, 8);

        RegisteredPayment payment = new RegisteredPayment(
                gatewayPaymentId,
                request.merchantPaymentId(),
                request.orderId(),
                request.amount(),
                request.currency(),
                request.customerEmail(),
                request.webhookUrl(),
                "REGISTERED",
                Instant.now()
        );

        payments.put(gatewayPaymentId, payment);

        log.info("Pagamento registrado no gateway: gatewayPaymentId={} merchantPaymentId={} webhook={}",
                gatewayPaymentId, request.merchantPaymentId(), request.webhookUrl());

        confirmationScheduler.scheduleConfirmation(
                gatewayPaymentId,
                payment,
                confirmed -> payments.put(gatewayPaymentId, confirmed)
        );

        return new RegisterPaymentResponse(
                gatewayPaymentId,
                "REGISTERED",
                "Pagamento aceito. Confirmação será enviada ao webhook via mTLS."
        );
    }

    public Map<String, RegisteredPayment> listPayments() {
        return Map.copyOf(payments);
    }

    public record RegisteredPayment(
            String gatewayPaymentId,
            String merchantPaymentId,
            String orderId,
            java.math.BigDecimal amount,
            String currency,
            String customerEmail,
            String webhookUrl,
            String status,
            Instant createdAt
    ) {
        RegisteredPayment withStatus(String newStatus) {
            return new RegisteredPayment(
                    gatewayPaymentId, merchantPaymentId, orderId, amount, currency,
                    customerEmail, webhookUrl, newStatus, createdAt
            );
        }
    }
}
