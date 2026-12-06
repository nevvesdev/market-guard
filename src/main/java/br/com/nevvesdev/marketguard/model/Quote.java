package br.com.nevvesdev.marketguard.model;

import java.math.BigDecimal;
import java.time.Instant;

public record Quote(
        String symbol,
        BigDecimal price,
        BigDecimal changePercent,
        BigDecimal high,
        BigDecimal low,
        BigDecimal volume,
        String source,
        Instant marketTime,
        Instant fetchedAt) {
}