package br.com.nevvesdev.marketguard.scheduler;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.MarketDataTimeoutException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import br.com.nevvesdev.marketguard.service.MarketSchedule;
import br.com.nevvesdev.marketguard.service.QuoteLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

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
    private ApplicationEventPublisher publisher;
    private QuoteCollector collector;

    @BeforeEach
    void setUp() {
        watchlist = mock(WatchlistRepository.class);
        snapshots = mock(QuoteSnapshotRepository.class);
        lookup = mock(QuoteLookupService.class);
        schedule = mock(MarketSchedule.class);
        publisher = mock(ApplicationEventPublisher.class);
        collector = new QuoteCollector(watchlist, snapshots, lookup, schedule, publisher);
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
        verify(publisher, times(2)).publishEvent(any(QuoteCollectedEvent.class));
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
        verify(publisher, times(1)).publishEvent(any(QuoteCollectedEvent.class));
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

    @Test
    void devePublicarEventoComIdDoItemEPrecoColetado() {
        WatchlistItem item = new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW);
        ReflectionTestUtils.setField(item, "id", 7L);
        when(schedule.isStockMarketOpen()).thenReturn(true);
        when(watchlist.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(item));
        when(lookup.lookup(AssetType.CRYPTO, "BTCUSDT")).thenReturn(quote());

        collector.collectOnce();

        ArgumentCaptor<QuoteCollectedEvent> captor = ArgumentCaptor.forClass(QuoteCollectedEvent.class);
        verify(publisher).publishEvent(captor.capture());
        QuoteCollectedEvent event = captor.getValue();
        assertThat(event.watchlistItemId()).isEqualTo(7L);
        assertThat(event.assetType()).isEqualTo(AssetType.CRYPTO);
        assertThat(event.symbol()).isEqualTo("BTCUSDT");
        assertThat(event.price()).isEqualByComparingTo("100");
        assertThat(event.fetchedAt()).isEqualTo(NOW);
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