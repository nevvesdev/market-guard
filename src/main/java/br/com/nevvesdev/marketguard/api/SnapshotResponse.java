package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;

import java.math.BigDecimal;
import java.time.Instant;

public record SnapshotResponse(
        BigDecimal price,
        BigDecimal changePercent,
        BigDecimal high,
        BigDecimal low,
        BigDecimal volume,
        String source,
        Instant marketTime,
        Instant fetchedAt) {

    public static SnapshotResponse from(QuoteSnapshot snapshot) {
        return new SnapshotResponse(
                snapshot.getPrice(),
                snapshot.getChangePercent(),
                snapshot.getHigh(),
                snapshot.getLow(),
                snapshot.getVolume(),
                snapshot.getSource(),
                snapshot.getMarketTime(),
                snapshot.getFetchedAt());
    }
}