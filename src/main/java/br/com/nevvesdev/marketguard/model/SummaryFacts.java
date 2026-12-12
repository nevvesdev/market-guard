package br.com.nevvesdev.marketguard.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SummaryFacts(
        String symbol,
        AssetType assetType,
        BigDecimal price,
        BigDecimal changePercent,
        BigDecimal high,
        BigDecimal low,
        String source,
        Instant marketTime,
        Instant fetchedAt,
        int snapshotCount,
        Instant observedSince,
        BigDecimal observedChangePercent,
        List<AlertFact> alerts) {

    public record AlertFact(
            AlertDirection direction,
            int windowMinutes,
            BigDecimal changePercent,
            Instant triggeredAt) {
    }
}