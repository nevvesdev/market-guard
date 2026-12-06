package br.com.nevvesdev.marketguard.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiQuote(
        String symbol,
        BigDecimal regularMarketPrice,
        BigDecimal regularMarketChangePercent,
        BigDecimal regularMarketDayHigh,
        BigDecimal regularMarketDayLow,
        BigDecimal regularMarketVolume,
        Instant regularMarketTime) {
}