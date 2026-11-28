package com.lab.gateway.service;

import com.lab.gateway.client.MerchantWebhookClient;
import com.lab.gateway.dto.WebhookConfirmationPayload;
import com.lab.gateway.service.PaymentGatewayService.RegisteredPayment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.function.Consumer;

/**
 * Serviço separado para @Async funcionar (Spring não intercepta self-invocation).
 */
@Service
public class PaymentConfirmationScheduler {

    private static final Logger log = LoggerFactory.getLogger(PaymentConfirmationScheduler.class);

    private final MerchantWebhookClient webhookClient;
    private final long confirmationDelayMs;

    public PaymentConfirmationScheduler(
            MerchantWebhookClient webhookClient,
            @Value("${lab.confirmation-delay-ms:2000}") long confirmationDelayMs
    ) {
        this.webhookClient = webhookClient;
        this.confirmationDelayMs = confirmationDelayMs;
    }

    @Async
    public void scheduleConfirmation(
            String gatewayPaymentId,
            RegisteredPayment payment,
            Consumer<RegisteredPayment> onConfirmed
    ) {
        try {
            log.info("Simulando processamento do pagamento {} por {}ms...", gatewayPaymentId, confirmationDelayMs);
            Thread.sleep(confirmationDelayMs);

            RegisteredPayment confirmed = payment.withStatus("CONFIRMED");
            onConfirmed.accept(confirmed);

            Instant confirmedAt = Instant.now();
            WebhookConfirmationPayload payload = new WebhookConfirmationPayload(
                    confirmed.gatewayPaymentId(),
                    confirmed.merchantPaymentId(),
                    confirmed.orderId(),
                    confirmed.amount(),
                    confirmed.currency(),
                    "CONFIRMED",
                    confirmedAt
            );

            webhookClient.notifyConfirmation(confirmed.webhookUrl(), payload);
            log.info("Confirmação do pagamento {} enviada com sucesso via mTLS", gatewayPaymentId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Confirmação interrompida para {}", gatewayPaymentId);
        } catch (Exception e) {
            log.error("Falha ao confirmar pagamento {} via webhook: {}", gatewayPaymentId, e.getMessage(), e);
        }
    }
}
