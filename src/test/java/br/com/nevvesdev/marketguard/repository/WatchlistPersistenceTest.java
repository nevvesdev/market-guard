package br.com.nevvesdev.marketguard.repository;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.support.PostgresTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "market.collector.enabled=false")
@Import(PostgresTestConfig.class)
class WatchlistPersistenceTest {

    @Autowired
    private WatchlistRepository watchlist;

    @Autowired
    private QuoteSnapshotRepository snapshots;

    @BeforeEach
    void clean() {
        snapshots.deleteAll();
        watchlist.deleteAll();
    }

    @Test
    void devePersistirEListarItensPorOrdemDeCriacao() {
        watchlist.save(new WatchlistItem(AssetType.CRYPTO, "ETHUSDT", Instant.parse("2026-12-05T10:00:00Z")));
        watchlist.save(new WatchlistItem(AssetType.STOCK, "PETR4", Instant.parse("2026-12-05T09:00:00Z")));

        assertThat(watchlist.findAllByOrderByCreatedAtAsc())
                .extracting(WatchlistItem::getSymbol)
                .containsExactly("PETR4", "ETHUSDT");
    }

    @Test
    void deveBloquearItemDuplicadoPelaConstraintDoBanco() {
        Instant now = Instant.parse("2026-12-05T10:00:00Z");
        watchlist.saveAndFlush(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", now));

        assertThatThrownBy(() -> watchlist.saveAndFlush(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", now)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deveGuardarSnapshotsEBuscarOsMaisRecentesPrimeiro() {
        Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-05T10:05:00Z");
        Instant t3 = Instant.parse("2026-12-05T10:10:00Z");
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("100.5", t1)));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("101.5", t2)));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("102.5", t3)));

        List<QuoteSnapshot> latest = snapshots.findByAssetTypeAndSymbolOrderByFetchedAtDesc(
                AssetType.CRYPTO, "BTCUSDT", Limit.of(2));

        assertThat(latest).extracting(QuoteSnapshot::getFetchedAt).containsExactly(t3, t2);
        assertThat(latest.get(0).getPrice()).isEqualByComparingTo("102.5");
        assertThat(latest.get(0).getSource()).isEqualTo("binance");
    }

    private static Quote quote(String price, Instant fetchedAt) {
        return new Quote(
                "BTCUSDT",
                new BigDecimal(price),
                new BigDecimal("0.5"),
                new BigDecimal("110"),
                new BigDecimal("90"),
                new BigDecimal("1000"),
                "binance",
                fetchedAt,
                fetchedAt);
    }
}