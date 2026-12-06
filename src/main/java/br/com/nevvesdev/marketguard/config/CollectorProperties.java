package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "market.collector")
public record CollectorProperties(
        @DefaultValue("10") int stockOpenHour,
        @DefaultValue("18") int stockCloseHour) {

    public CollectorProperties {
        if (stockOpenHour < 0 || stockCloseHour > 24 || stockOpenHour >= stockCloseHour) {
            throw new IllegalArgumentException(
                    "market.collector.stock-open-hour deve ser menor que stock-close-hour, entre 0 e 24");
        }
    }
}