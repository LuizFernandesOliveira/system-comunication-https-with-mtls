package com.lab.merchant.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@Tag(name = "Lab", description = "Informações do laboratório")
public class LabInfoController {

    @Operation(summary = "Info do merchant-api")
    @GetMapping("/")
    public Map<String, Object> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("system", "merchant-api");
        body.put("role", "Sistema A — Loja / Merchant");
        body.put("mtls", "enabled on :8443 (client-auth: need)");
        body.put("swaggerUi", "http://localhost:8080/swagger-ui.html");
        body.put("openApiJson", "http://localhost:8080/v3/api-docs");
        body.put("description", "Recebe pedidos, cadastra pagamento no gateway (mTLS) e recebe webhook de confirmação (mTLS).");
        return body;
    }
}
