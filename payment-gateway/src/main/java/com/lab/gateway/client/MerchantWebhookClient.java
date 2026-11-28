package com.lab.gateway.client;

import com.lab.gateway.dto.WebhookConfirmationPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Cliente HTTP mTLS do payment-gateway → merchant-api (webhook).
 */
@Component
public class MerchantWebhookClient {

    private static final Logger log = LoggerFactory.getLogger(MerchantWebhookClient.class);

    private final RestClient mtlsRestClient;

    public MerchantWebhookClient(RestClient mtlsRestClient) {
        this.mtlsRestClient = mtlsRestClient;
    }

    public void notifyConfirmation(String webhookUrl, WebhookConfirmationPayload payload) {
        log.info("→ [mTLS] Chamando webhook do merchant: POST {}", webhookUrl);
        log.debug("   Payload: {}", payload);

        ResponseEntity<Map<String, Object>> response = mtlsRestClient.post()
                .uri(webhookUrl)
                .body(payload)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});

        log.info("← [mTLS] Resposta do webhook: status={} body={}",
                response.getStatusCode(), response.getBody());
    }
}
