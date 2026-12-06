package br.com.nevvesdev.marketguard.scheduler;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.MarketDataTimeoutException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import br.com.nevvesdev.marketguard.service.MarketSchedule;
import br.com.nevvesdev.marketguard.service.QuoteLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuoteCollectorTest {

    private static final Instant NOW = Instant.parse("2026-12-07T14:00:00Z");

    private WatchlistRepository watchlist;
    private QuoteSnapshotRepository snapshots;
    private QuoteLookupService lookup;
    private MarketSchedule schedule;
    private QuoteCollector collector;

    @BeforeEach
    void setUp() {
        watchlist = mock(WatchlistRepository.class);
        snapshots = mock(QuoteSnapshotRepository.class);
        lookup = mock(QuoteLookupService.class);
        schedule = mock(MarketSchedule.class);
        collector = new QuoteCollector(watchlist, snapshots, lookup, schedule);
    }

    @Test
    void deveColetarTodosOsAtivosComOPregaoAberto() {
        when(schedule.isStockMarketOpen()).thenReturn(true);
        when(watchlist.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(
                new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW),
                new WatchlistItem(AssetType.STOCK, "PETR4", NOW)));
        when(lookup.lookup(any(AssetType.class), anyString())).thenReturn(quote());

        CollectionResult result = collector.collectOnce();

        assertThat(result).isEqualTo(new CollectionResult(2, 0, 0));
        verify(snapshots, times(2)).save(any(QuoteSnapshot.class));
    }

    @Test
    void deveIgnorarAcoesForaDoPregaoEColetarCripto() {
        when(schedule.isStockMarketOpen()).thenReturn(false);
        when(watchlist.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(
                new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW),
                new WatchlistItem(AssetType.STOCK, "PETR4", NOW)));
        when(lookup.lookup(AssetType.CRYPTO, "BTCUSDT")).thenReturn(quote());

        CollectionResult result = collector.collectOnce();

        assertThat(result).isEqualTo(new CollectionResult(1, 0, 1));
        verify(lookup, never()).lookup(eq(AssetType.STOCK), anyString());
    }

    @Test
    void deveContinuarColetandoQuandoUmProvedorFalha() {
        when(schedule.isStockMarketOpen()).thenReturn(true);
        when(watchlist.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(
                new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW),
                new WatchlistItem(AssetType.CRYPTO, "ETHUSDT", NOW)));
        when(lookup.lookup(AssetType.CRYPTO, "BTCUSDT"))
                .thenThrow(new MarketDataTimeoutException("binance", new RuntimeException("timeout")));
        when(lookup.lookup(AssetType.CRYPTO, "ETHUSDT")).thenReturn(quote());

        CollectionResult result = collector.collectOnce();

        assertThat(result).isEqualTo(new CollectionResult(1, 1, 0));
    }

    @Test
    void deveContinuarColetandoAposErroInesperado() {
        when(schedule.isStockMarketOpen()).thenReturn(true);
        when(watchlist.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(
                new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW),
                new WatchlistItem(AssetType.CRYPTO, "ETHUSDT", NOW)));
        when(lookup.lookup(AssetType.CRYPTO, "BTCUSDT")).thenThrow(new IllegalStateException("falha"));
        when(lookup.lookup(AssetType.CRYPTO, "ETHUSDT")).thenReturn(quote());

        CollectionResult result = collector.collectOnce();

        assertThat(result).isEqualTo(new CollectionResult(1, 1, 0));
    }

    private static Quote quote() {
        return new Quote(
                "X",
                new BigDecimal("100"),
                BigDecimal.ONE,
                new BigDecimal("101"),
                new BigDecimal("99"),
                new BigDecimal("1000"),
                "binance",
                NOW,
                NOW);
    }
}