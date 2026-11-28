package com.lab.gateway.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI gatewayOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Payment Gateway — Sistema B")
                        .description("""
                                Gateway de pagamento do laboratório mTLS.

                                ## Servers

                                1. **HTTP lab (:8081)** — use no browser / Try it out.
                                2. **HTTPS mTLS (:8444)** — exige certificado de cliente (teste com curl).

                                Mesmo testando pela porta HTTP, quando o merchant chama este gateway
                                (ou quando o webhook dispara), a conversa entre sistemas é mTLS.
                                """)
                        .version("1.0.0")
                        .contact(new Contact().name("Lab mTLS")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8081")
                                .description("HTTP lab — Try it out no browser (SEM certificado cliente)"),
                        new Server()
                                .url("https://localhost:8444")
                                .description("HTTPS mTLS — exige cert (use curl; browser sozinho falha)")
                ));
    }
}
