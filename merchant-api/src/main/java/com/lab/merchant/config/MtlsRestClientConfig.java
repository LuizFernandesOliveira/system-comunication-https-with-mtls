package com.lab.merchant.config;

import org.springframework.boot.restclient.autoconfigure.RestClientSsl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * RestClient com mTLS via SSL bundle "server".
 *
 * Ao chamar o payment-gateway:
 *  1. Apresenta o keystore do merchant-api (prova "eu sou o A")
 *  2. Valida o certificado do gateway usando o truststore (confia na pública do B)
 */
@Configuration
public class MtlsRestClientConfig {

    @Bean
    public RestClient mtlsRestClient(RestClient.Builder restClientBuilder, RestClientSsl ssl) {
        return restClientBuilder
                .apply(ssl.fromBundle("server"))
                .build();
    }
}
