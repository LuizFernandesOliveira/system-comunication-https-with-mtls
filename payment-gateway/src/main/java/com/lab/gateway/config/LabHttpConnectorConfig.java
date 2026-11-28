package com.lab.gateway.config;

import org.apache.catalina.connector.Connector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Porta HTTP extra só para o laboratório (Swagger UI + "Try it out" no browser).
 *
 * - :8081 HTTP  → testes manuais via Swagger (sem mTLS)
 * - :8444 HTTPS → mTLS real (comunicação entre sistemas)
 */
@Configuration
public class LabHttpConnectorConfig {

    @Value("${lab.http-port:8081}")
    private int httpPort;

    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> labHttpConnector() {
        return factory -> factory.addAdditionalConnectors(createHttpConnector());
    }

    private Connector createHttpConnector() {
        Connector connector = new Connector("org.apache.coyote.http11.Http11NioProtocol");
        connector.setScheme("http");
        connector.setPort(httpPort);
        connector.setSecure(false);
        return connector;
    }
}
