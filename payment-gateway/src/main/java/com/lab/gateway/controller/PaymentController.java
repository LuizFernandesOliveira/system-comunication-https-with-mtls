package com.lab.gateway.controller;

import com.lab.gateway.dto.RegisterPaymentRequest;
import com.lab.gateway.dto.RegisterPaymentResponse;
import com.lab.gateway.service.PaymentGatewayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.cert.X509Certificate;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Pagamentos", description = "Registro de pagamentos no gateway")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentGatewayService paymentGatewayService;

    public PaymentController(PaymentGatewayService paymentGatewayService) {
        this.paymentGatewayService = paymentGatewayService;
    }

    @Operation(
            summary = "Registrar pagamento + webhook",
            description = """
                    Normalmente chamado pelo merchant-api via mTLS.
                    Após ~2s o gateway confirma no webhook do merchant (também mTLS).
                    """
    )
    @PostMapping("/register")
    public ResponseEntity<RegisterPaymentResponse> register(
            @Valid @RequestBody RegisterPaymentRequest request,
            HttpServletRequest httpRequest
    ) {
        Object certAttr = httpRequest.getAttribute("jakarta.servlet.request.X509Certificate");
        if (certAttr instanceof X509Certificate[] certs && certs.length > 0) {
            log.info("Registro autenticado via mTLS. Cliente: {}", certs[0].getSubjectX500Principal());
        } else {
            log.debug("Registro via porta HTTP lab (sem certificado de cliente)");
        }

        RegisterPaymentResponse response = paymentGatewayService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Listar pagamentos no gateway")
    @GetMapping
    public ResponseEntity<Map<String, PaymentGatewayService.RegisteredPayment>> list() {
        return ResponseEntity.ok(paymentGatewayService.listPayments());
    }
}
