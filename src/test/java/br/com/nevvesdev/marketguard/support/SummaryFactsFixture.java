package br.com.nevvesdev.marketguard.support;

import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.model.SummaryFacts.AlertFact;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class SummaryFactsFixture {

    public static final Instant MARKET_TIME = Instant.parse("2026-12-05T19:59:00Z");
    public static final Instant FETCHED_AT = Instant.parse("2026-12-05T20:00:00Z");
    public static final Instant SINCE = Instant.parse("2026-12-05T10:00:00Z");

    private SummaryFactsFixture() {
    }

    public static SummaryFacts crypto() {
        AlertFact alert = new AlertFact(AlertDirection.DROP, 60, new BigDecimal("-4.0000"), FETCHED_AT);
        return facts("BTCUSDT", AssetType.CRYPTO, "binance", new BigDecimal("1.2345"), List.of(alert));
    }

    public static SummaryFacts cryptoWithoutHistory() {
        return facts("BTCUSDT", AssetType.CRYPTO, "binance", null, List.of());
    }

    public static SummaryFacts stock() {
        return facts("PETR4", AssetType.STOCK, "brapi", new BigDecimal("1.2345"), List.of());
    }

    private static SummaryFacts facts(String symbol,
                                      AssetType assetType,
                                      String source,
                                      BigDecimal observedChange,
                                      List<AlertFact> alerts) {
        return new SummaryFacts(
                symbol,
                assetType,
                new BigDecimal("67000.50000000"),
                new BigDecimal("-0.371"),
                new BigDecimal("67800"),
                new BigDecimal("66500"),
                source,
                MARKET_TIME,
                FETCHED_AT,
                12,
                SINCE,
                observedChange,
                alerts);
    }
}