package br.com.nevvesdev.marketguard.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BinanceTicker(
        String symbol,
        String lastPrice,
        String priceChangePercent,
        String highPrice,
        String lowPrice,
        String volume,
        long closeTime) {
}