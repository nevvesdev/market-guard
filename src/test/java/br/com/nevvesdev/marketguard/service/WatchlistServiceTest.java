package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.DuplicateWatchlistItemException;
import br.com.nevvesdev.marketguard.exception.InvalidSymbolException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WatchlistServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    private WatchlistRepository watchlist;
    private QuoteSnapshotRepository snapshots;
    private QuoteLookupService lookup;
    private WatchlistService service;

    @BeforeEach
    void setUp() {
        watchlist = mock(WatchlistRepository.class);
        snapshots = mock(QuoteSnapshotRepository.class);
        lookup = mock(QuoteLookupService.class);
        service = new WatchlistService(watchlist, snapshots, lookup, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void deveNormalizarSalvarItemEPrimeiroSnapshot() {
        when(lookup.lookup(AssetType.CRYPTO, "BTCUSDT")).thenReturn(quote("BTCUSDT"));
        when(watchlist.save(any(WatchlistItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WatchlistItem item = service.add(AssetType.CRYPTO, " btcusdt ");

        assertThat(item.getSymbol()).isEqualTo("BTCUSDT");
        assertThat(item.getAssetType()).isEqualTo(AssetType.CRYPTO);
        assertThat(item.getCreatedAt()).isEqualTo(NOW);
        verify(snapshots).save(any(QuoteSnapshot.class));
    }

    @Test
    void deveRejeitarSimboloInvalidoSemConsultarOProvedor() {
        assertThatThrownBy(() -> service.add(AssetType.STOCK, "12345"))
                .isInstanceOf(InvalidSymbolException.class);

        verifyNoInteractions(lookup, snapshots);
    }

    @Test
    void deveRejeitarItemJaMonitoradoSemConsultarOProvedor() {
        when(watchlist.existsByAssetTypeAndSymbol(AssetType.CRYPTO, "BTCUSDT")).thenReturn(true);

        assertThatThrownBy(() -> service.add(AssetType.CRYPTO, "BTCUSDT"))
                .isInstanceOf(DuplicateWatchlistItemException.class);

        verifyNoInteractions(lookup);
    }

    @Test
    void deveTraduzirViolacaoDeUnicidadeEmDuplicidadeSemSalvarSnapshot() {
        when(lookup.lookup(AssetType.CRYPTO, "BTCUSDT")).thenReturn(quote("BTCUSDT"));
        when(watchlist.save(any(WatchlistItem.class))).thenThrow(new DataIntegrityViolationException("duplicado"));

        assertThatThrownBy(() -> service.add(AssetType.CRYPTO, "BTCUSDT"))
                .isInstanceOf(DuplicateWatchlistItemException.class);

        verifyNoInteractions(snapshots);
    }

    @Test
    void naoDeveSalvarNadaQuandoProvedorNaoConheceOAtivo() {
        when(lookup.lookup(AssetType.CRYPTO, "ZZZZZZ"))
                .thenThrow(new SymbolNotFoundException("binance", "ZZZZZZ"));

        assertThatThrownBy(() -> service.add(AssetType.CRYPTO, "ZZZZZZ"))
                .isInstanceOf(SymbolNotFoundException.class);

        verify(watchlist, never()).save(any(WatchlistItem.class));
        verifyNoInteractions(snapshots);
    }

    @Test
    void deveRejeitarRemocaoDeItemInexistente() {
        when(watchlist.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.remove(99L))
                .isInstanceOf(WatchlistItemNotFoundException.class);

        verify(watchlist, never()).deleteById(any());
    }

    @Test
    void deveRemoverItemExistente() {
        when(watchlist.existsById(1L)).thenReturn(true);

        service.remove(1L);

        verify(watchlist).deleteById(1L);
    }

    @Test
    void deveBuscarHistoricoPeloTipoESimboloDoItem() {
        when(watchlist.findById(1L)).thenReturn(Optional.of(new WatchlistItem(AssetType.STOCK, "PETR4", NOW)));
        QuoteSnapshot snapshot = QuoteSnapshot.of(AssetType.STOCK, "PETR4", quote("PETR4"));
        when(snapshots.findByAssetTypeAndSymbolOrderByFetchedAtDesc(
                eq(AssetType.STOCK), eq("PETR4"), any(Limit.class))).thenReturn(List.of(snapshot));

        List<QuoteSnapshot> history = service.history(1L, 5);

        assertThat(history).containsExactly(snapshot);
    }

    private static Quote quote(String symbol) {
        return new Quote(
                symbol,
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