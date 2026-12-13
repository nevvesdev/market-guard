package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "market.guardrails")
public record GuardrailProperties(@DefaultValue("1200") int maxSummaryCharacters) {

    public GuardrailProperties {
        if (maxSummaryCharacters <= 0) {
            throw new IllegalArgumentException("market.guardrails.max-summary-characters deve ser positivo");
        }
    }
}