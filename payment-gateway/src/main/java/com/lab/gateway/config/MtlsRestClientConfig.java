package com.lab.gateway.config;

import org.springframework.boot.restclient.autoconfigure.RestClientSsl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * RestClient com mTLS via SSL bundle "server" para chamar o webhook do merchant.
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
