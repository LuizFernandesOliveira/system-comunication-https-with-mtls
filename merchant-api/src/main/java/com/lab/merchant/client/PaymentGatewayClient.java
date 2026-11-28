package com.lab.merchant.client;

import com.lab.merchant.dto.GatewayRegisterRequest;
import com.lab.merchant.dto.GatewayRegisterResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP mTLS do merchant-api → payment-gateway (RestClient + SSL bundle).
 */
@Component
public class PaymentGatewayClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayClient.class);

    private final RestClient mtlsRestClient;
    private final String baseUrl;

    public PaymentGatewayClient(
            RestClient mtlsRestClient,
            @Value("${lab.payment-gateway.base-url}") String baseUrl
    ) {
        this.mtlsRestClient = mtlsRestClient;
        this.baseUrl = baseUrl;
    }

    public GatewayRegisterResponse registerPayment(GatewayRegisterRequest request) {
        String url = baseUrl + "/api/payments/register";
        log.info("→ [mTLS] Chamando payment-gateway: POST {}", url);
        log.debug("   Payload: {}", request);

        ResponseEntity<GatewayRegisterResponse> response = mtlsRestClient.post()
                .uri(url)
                .body(request)
                .retrieve()
                .toEntity(GatewayRegisterResponse.class);

        log.info("← [mTLS] Resposta do payment-gateway: status={} body={}",
                response.getStatusCode(), response.getBody());

        return response.getBody();
    }
}
