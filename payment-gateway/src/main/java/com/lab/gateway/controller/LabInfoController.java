package com.lab.gateway.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@Tag(name = "Lab", description = "Informações do laboratório")
public class LabInfoController {

    @Operation(summary = "Info do payment-gateway")
    @GetMapping("/")
    public Map<String, Object> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("system", "payment-gateway");
        body.put("role", "Sistema B — Gateway de Pagamento");
        body.put("mtls", "enabled on :8444 (client-auth: need)");
        body.put("swaggerUi", "http://localhost:8081/swagger-ui.html");
        body.put("openApiJson", "http://localhost:8081/v3/api-docs");
        body.put("description", "Recebe cadastro de pagamento via mTLS e confirma via webhook mTLS no merchant.");
        return body;
    }
}
