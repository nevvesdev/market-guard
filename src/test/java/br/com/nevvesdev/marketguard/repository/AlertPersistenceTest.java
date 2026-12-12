package br.com.nevvesdev.marketguard.repository;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.support.PostgresTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Limit;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "market.collector.enabled=false")
@Import(PostgresTestConfig.class)
class AlertPersistenceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    @Autowired
    private WatchlistRepository watchlist;

    @Autowired
    private QuoteSnapshotRepository snapshots;

    @Autowired
    private AlertRuleRepository rules;

    @Autowired
    private AlertEventRepository events;

    @BeforeEach
    void clean() {
        snapshots.deleteAll();
        watchlist.deleteAll();
    }

    @Test
    void devePersistirRegraEBuscarPorItemDaWatchlist() {
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW));
        rules.save(new AlertRule(item.getId(), AlertDirection.DROP, new BigDecimal("3.5"), 60, 30, NOW));

        List<AlertRule> found = rules.findByWatchlistItemId(item.getId());

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getDirection()).isEqualTo(AlertDirection.DROP);
        assertThat(found.get(0).getThresholdPercent()).isEqualByComparingTo("3.5");
        assertThat(found.get(0).getLastTriggeredAt()).isNull();
    }

    @Test
    void deveBuscarSnapshotDeReferenciaMaisRecenteAteOLimiteDaJanela() {
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("103", NOW.minus(Duration.ofMinutes(30)))));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("101", NOW.minus(Duration.ofMinutes(90)))));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("99", NOW.minus(Duration.ofMinutes(150)))));

        Optional<QuoteSnapshot> reference = snapshots
                .findFirstByAssetTypeAndSymbolAndFetchedAtLessThanEqualOrderByFetchedAtDesc(
                        AssetType.CRYPTO, "BTCUSDT", NOW.minus(Duration.ofMinutes(60)));
        Optional<QuoteSnapshot> semHistorico = snapshots
                .findFirstByAssetTypeAndSymbolAndFetchedAtLessThanEqualOrderByFetchedAtDesc(
                        AssetType.CRYPTO, "BTCUSDT", NOW.minus(Duration.ofMinutes(200)));

        assertThat(reference).isPresent();
        assertThat(reference.get().getPrice()).isEqualByComparingTo("101");
        assertThat(semHistorico).isEmpty();
    }

    @Test
    void deveRemoverRegrasEEventosEmCascataAoRemoverOItem() {
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW));
        AlertRule rule = rules.save(new AlertRule(item.getId(), AlertDirection.DROP, new BigDecimal("3"), 60, 30, NOW));
        events.save(AlertEvent.of(rule, collected(item.getId(), NOW), new BigDecimal("100"), new BigDecimal("-4")));

        watchlist.deleteById(item.getId());

        assertThat(rules.count()).isZero();
        assertThat(events.count()).isZero();
    }

    @Test
    void deveListarEventosMaisRecentesPrimeiro() {
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW));
        AlertRule rule = rules.save(new AlertRule(item.getId(), AlertDirection.ANY, new BigDecimal("1"), 60, 0, NOW));
        Instant later = NOW.plus(Duration.ofMinutes(5));
        events.save(AlertEvent.of(rule, collected(item.getId(), NOW), new BigDecimal("100"), new BigDecimal("-2")));
        events.save(AlertEvent.of(rule, collected(item.getId(), later), new BigDecimal("100"), new BigDecimal("-3")));

        List<AlertEvent> latest = events.findAllByOrderByTriggeredAtDesc(Limit.of(1));

        assertThat(latest).hasSize(1);
        assertThat(latest.get(0).getTriggeredAt()).isEqualTo(later);
        assertThat(latest.get(0).getChangePercent()).isEqualByComparingTo("-3");
    }

    private static QuoteCollectedEvent collected(Long itemId, Instant at) {
        return new QuoteCollectedEvent(itemId, AssetType.CRYPTO, "BTCUSDT", new BigDecimal("96"), at);
    }

    private static Quote quote(String price, Instant fetchedAt) {
        return new Quote(
                "BTCUSDT",
                new BigDecimal(price),
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                "binance",
                fetchedAt,
                fetchedAt);
    }
}