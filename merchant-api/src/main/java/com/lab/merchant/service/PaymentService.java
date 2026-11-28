package com.lab.merchant.service;

import com.lab.merchant.client.PaymentGatewayClient;
import com.lab.merchant.dto.CreatePaymentRequest;
import com.lab.merchant.dto.GatewayRegisterRequest;
import com.lab.merchant.dto.GatewayRegisterResponse;
import com.lab.merchant.dto.PaymentResponse;
import com.lab.merchant.dto.WebhookConfirmationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentGatewayClient gatewayClient;
    private final String webhookUrl;
    private final Map<String, PaymentResponse> payments = new ConcurrentHashMap<>();

    public PaymentService(
            PaymentGatewayClient gatewayClient,
            @Value("${lab.webhook.url}") String webhookUrl
    ) {
        this.gatewayClient = gatewayClient;
        this.webhookUrl = webhookUrl;
    }

    public PaymentResponse createPayment(CreatePaymentRequest request) {
        String paymentId = "pay_" + UUID.randomUUID().toString().substring(0, 8);

        log.info("Criando pagamento local paymentId={} orderId={} amount={} {}",
                paymentId, request.orderId(), request.amount(), request.currency());

        GatewayRegisterRequest gatewayRequest = new GatewayRegisterRequest(
                paymentId,
                request.orderId(),
                request.amount(),
                request.currency(),
                request.customerEmail(),
                webhookUrl
        );

        GatewayRegisterResponse gatewayResponse = gatewayClient.registerPayment(gatewayRequest);

        PaymentResponse payment = new PaymentResponse(
                paymentId,
                request.orderId(),
                request.amount(),
                request.currency(),
                "PENDING",
                gatewayResponse.gatewayPaymentId(),
                Instant.now(),
                null,
                "Pagamento cadastrado no gateway. Aguardando confirmação via webhook."
        );

        payments.put(paymentId, payment);
        log.info("Pagamento {} registrado. gatewayPaymentId={}", paymentId, gatewayResponse.gatewayPaymentId());
        return payment;
    }

    public PaymentResponse confirmFromWebhook(WebhookConfirmationRequest confirmation) {
        log.info("← Webhook de confirmação recebido: gatewayPaymentId={} merchantPaymentId={} status={}",
                confirmation.gatewayPaymentId(),
                confirmation.merchantPaymentId(),
                confirmation.status());

        PaymentResponse existing = payments.get(confirmation.merchantPaymentId());
        if (existing == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Pagamento não encontrado: " + confirmation.merchantPaymentId()
            );
        }

        PaymentResponse confirmed = new PaymentResponse(
                existing.paymentId(),
                existing.orderId(),
                existing.amount(),
                existing.currency(),
                confirmation.status(),
                confirmation.gatewayPaymentId(),
                existing.createdAt(),
                confirmation.confirmedAt(),
                "Pagamento confirmado pelo gateway via webhook mTLS."
        );

        payments.put(confirmed.paymentId(), confirmed);
        log.info("Pagamento {} atualizado para status={}", confirmed.paymentId(), confirmed.status());
        return confirmed;
    }

    public PaymentResponse getPayment(String paymentId) {
        PaymentResponse payment = payments.get(paymentId);
        if (payment == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagamento não encontrado: " + paymentId);
        }
        return payment;
    }

    public Map<String, PaymentResponse> listPayments() {
        return Map.copyOf(payments);
    }
}
