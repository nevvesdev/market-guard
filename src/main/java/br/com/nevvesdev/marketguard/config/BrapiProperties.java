package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "market.brapi")
public record BrapiProperties(
        @DefaultValue("https://brapi.dev") String baseUrl,
        @DefaultValue("") String token) {

    public BrapiProperties {
        token = token == null ? "" : token.strip();
    }

    public boolean hasToken() {
        return !token.isEmpty();
    }

    @Override
    public String toString() {
        return "BrapiProperties[baseUrl=" + baseUrl + ", token=***]";
    }
}