package com.elio.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${services.rag-service.url}")
    private String ragServiceUrl;

    @Value("${services.ingestion-service.url}")
    private String ingestionServiceUrl;

    @Bean("ragWebClient")
    public WebClient ragWebClient() {
        return WebClient.builder().baseUrl(ragServiceUrl).build();
    }

    @Bean("ingestionWebClient")
    public WebClient ingestionWebClient() {
        return WebClient.builder().baseUrl(ingestionServiceUrl).build();
    }
}
