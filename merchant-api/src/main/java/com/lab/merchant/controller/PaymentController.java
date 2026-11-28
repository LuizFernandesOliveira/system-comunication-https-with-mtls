package com.lab.merchant.controller;

import com.lab.merchant.dto.CreatePaymentRequest;
import com.lab.merchant.dto.PaymentResponse;
import com.lab.merchant.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.cert.X509Certificate;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Pagamentos", description = "Cadastro e consulta de pagamentos na loja")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(
            summary = "Cadastrar pagamento (fluxo E2E)",
            description = """
                    Ponto de entrada do laboratório.
                    O merchant registra o pagamento localmente e chama o payment-gateway via **mTLS**.
                    Depois de ~2s o gateway confirma no webhook (também mTLS) e o status vira CONFIRMED.
                    """
    )
    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody CreatePaymentRequest request,
            HttpServletRequest httpRequest
    ) {
        logClientCertificate(httpRequest, "POST /api/payments");
        PaymentResponse response = paymentService.createPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Consultar pagamento por ID")
    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable String paymentId) {
        return ResponseEntity.ok(paymentService.getPayment(paymentId));
    }

    @Operation(summary = "Listar pagamentos")
    @GetMapping
    public ResponseEntity<Map<String, PaymentResponse>> listPayments() {
        return ResponseEntity.ok(paymentService.listPayments());
    }

    private void logClientCertificate(HttpServletRequest request, String endpoint) {
        Object certAttr = request.getAttribute("jakarta.servlet.request.X509Certificate");
        if (certAttr instanceof X509Certificate[] certs && certs.length > 0) {
            log.info("Certificado do cliente em {}: subject={}", endpoint, certs[0].getSubjectX500Principal());
        } else {
            log.debug("Chamada sem certificado de cliente em {} (esperado na porta HTTP lab)", endpoint);
        }
    }
}
