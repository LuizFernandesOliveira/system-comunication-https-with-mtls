package com.lab.merchant.config;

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
    public OpenAPI merchantOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Merchant API — Sistema A")
                        .description("""
                                Loja do laboratório mTLS.

                                ## Servers neste Swagger

                                1. **HTTP lab (:8080)** — use este no browser / Try it out.
                                2. **HTTPS mTLS (:8443)** — exige certificado de cliente.
                                   O Swagger no browser **não** envia esse certificado sozinho.
                                   Para testar mTLS como cliente, use `curl` (ou importe o cert no Windows).

                                ## O que já é mTLS mesmo no HTTP lab

                                Ao rodar `POST /api/payments` pela porta 8080, o merchant ainda chama
                                o gateway em `https://payment-gateway:8444` **com certificado** (mTLS A→B),
                                e o gateway confirma no webhook **com certificado** (mTLS B→A).
                                Veja isso nos logs: `docker compose logs -f`.
                                """)
                        .version("1.0.0")
                        .contact(new Contact().name("Lab mTLS")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("HTTP lab — Try it out no browser (SEM certificado cliente)"),
                        new Server()
                                .url("https://localhost:8443")
                                .description("HTTPS mTLS — exige cert (use curl; browser sozinho falha)")
                ));
    }
}
