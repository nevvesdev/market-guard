package br.com.nevvesdev.marketguard.model;

import java.math.BigDecimal;
import java.time.Instant;

public record Quote(
        String symbol,
        BigDecimal price,
        BigDecimal changePercent24h,
        BigDecimal high24h,
        BigDecimal low24h,
        BigDecimal volume24h,
        String source,
        Instant fetchedAt) {
}