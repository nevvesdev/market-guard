package br.com.nevvesdev.marketguard.model;

import java.math.BigDecimal;
import java.time.Instant;

public record QuoteCollectedEvent(
        Long watchlistItemId,
        AssetType assetType,
        String symbol,
        BigDecimal price,
        Instant fetchedAt) {
}