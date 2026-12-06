package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "market.binance")
public record BinanceProperties(
        @DefaultValue("https://data-api.binance.vision") String baseUrl) {
}