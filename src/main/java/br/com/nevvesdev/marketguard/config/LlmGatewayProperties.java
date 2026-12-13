package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "market.llm-gateway")
public record LlmGatewayProperties(
        @DefaultValue("http://localhost:8081") String baseUrl,
        @DefaultValue("30s") Duration readTimeout) {

    public LlmGatewayProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("market.llm-gateway.base-url é obrigatório");
        }
        if (readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("market.llm-gateway.read-timeout deve ser positivo");
        }
    }
}