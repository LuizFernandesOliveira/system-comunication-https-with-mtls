package com.lab.merchant.controller;

import com.lab.merchant.dto.PaymentResponse;
import com.lab.merchant.dto.WebhookConfirmationRequest;
import com.lab.merchant.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.cert.X509Certificate;
import java.util.Map;

@RestController
@RequestMapping("/api/webhooks")
@Tag(name = "Webhooks", description = "Callbacks recebidos do payment-gateway (em produção via mTLS)")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final PaymentService paymentService;

    public WebhookController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(
            summary = "Confirmação de pagamento (webhook)",
            description = "Chamado pelo payment-gateway após processar o pagamento. No Docker isso ocorre via mTLS."
    )
    @PostMapping("/payment-confirmation")
    public ResponseEntity<Map<String, Object>> confirmPayment(
            @Valid @RequestBody WebhookConfirmationRequest request,
            HttpServletRequest httpRequest
    ) {
        Object certAttr = httpRequest.getAttribute("jakarta.servlet.request.X509Certificate");
        if (certAttr instanceof X509Certificate[] certs && certs.length > 0) {
            log.info("Webhook autenticado via mTLS. Cliente: {}", certs[0].getSubjectX500Principal());
        }

        PaymentResponse updated = paymentService.confirmFromWebhook(request);

        return ResponseEntity.ok(Map.of(
                "received", true,
                "paymentId", updated.paymentId(),
                "status", updated.status()
        ));
    }
}
