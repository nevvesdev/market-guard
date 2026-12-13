package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.client.LlmGatewayClient;
import br.com.nevvesdev.marketguard.config.GuardrailProperties;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.LlmUnavailableException;
import br.com.nevvesdev.marketguard.exception.NoMarketDataException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.guardrail.GuardrailChain;
import br.com.nevvesdev.marketguard.guardrail.LengthGuardrail;
import br.com.nevvesdev.marketguard.guardrail.NumberGroundingGuardrail;
import br.com.nevvesdev.marketguard.guardrail.RecommendationGuardrail;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.MarketSummary;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.model.SummaryStatus;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Limit;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MarketSummaryServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    private WatchlistRepository watchlist;
    private QuoteSnapshotRepository snapshots;
    private AlertEventRepository events;
    private LlmGatewayClient llm;
    private MarketSummaryService service;
    private SimpleMeterRegistry registry;

    @BeforeEach
    void setUp() {
        watchlist = mock(WatchlistRepository.class);
        snapshots = mock(QuoteSnapshotRepository.class);
        events = mock(AlertEventRepository.class);
        llm = mock(LlmGatewayClient.class);
        GuardrailChain guardrails = new GuardrailChain(List.of(
                new RecommendationGuardrail(),
                new NumberGroundingGuardrail(),
                new LengthGuardrail(new GuardrailProperties(1200))));
        registry = new SimpleMeterRegistry();
        service = new MarketSummaryService(
                watchlist, snapshots, events, llm, guardrails, new SummaryMetrics(registry),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void deveGerarResumoComOsFatosUsadosEOHorarioDeGeracao() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenReturn("Resumo gerado.");

        MarketSummary summary = service.summarize(1L);

        assertThat(summary.summary()).isEqualTo("Resumo gerado.");
        assertThat(summary.facts().symbol()).isEqualTo("BTCUSDT");
        assertThat(summary.facts().price()).isEqualByComparingTo("100");
        assertThat(summary.generatedAt()).isEqualTo(NOW);
    }

    @Test
    void devePassarAoGatewayOPromptMontadoComOsFatos() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenReturn("Resumo gerado.");

        service.summarize(1L);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(llm).ask(captor.capture());
        assertThat(captor.getValue()).contains("Ativo: BTCUSDT").contains("Preço: 100").contains("Fonte: binance");
    }

    @Test
    void deveRejeitarItemInexistente() {
        when(watchlist.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.summarize(9L)).isInstanceOf(WatchlistItemNotFoundException.class);

        verifyNoInteractions(llm);
    }

    @Test
    void deveRejeitarItemSemCotacoesColetadasSemChamarOGateway() {
        when(watchlist.findById(1L)).thenReturn(Optional.of(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW)));
        when(snapshots.findByAssetTypeAndSymbolOrderByFetchedAtDesc(
                eq(AssetType.CRYPTO), eq("BTCUSDT"), any(Limit.class))).thenReturn(List.of());

        assertThatThrownBy(() -> service.summarize(1L)).isInstanceOf(NoMarketDataException.class);

        verifyNoInteractions(llm);
    }

    @Test
    void devePropagarFalhaDoGateway() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenThrow(new LlmUnavailableException("fora do ar"));

        assertThatThrownBy(() -> service.summarize(1L)).isInstanceOf(LlmUnavailableException.class);
    }

    @Test
    void deveMarcarComoVerificadoEIncluirAtribuicao() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenReturn("Resumo gerado.");

        MarketSummary summary = service.summarize(1L);

        assertThat(summary.guardrail().status()).isEqualTo(SummaryStatus.VERIFIED);
        assertThat(summary.guardrail().violations()).isEmpty();
        assertThat(summary.attribution()).contains("Fonte: binance");
    }

    @Test
    void deveSubstituirTextoComRecomendacaoPeloResumoDeterministico() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenReturn("Recomendo comprar agora.");

        MarketSummary summary = service.summarize(1L);

        assertThat(summary.guardrail().status()).isEqualTo(SummaryStatus.FALLBACK);
        assertThat(summary.guardrail().violations()).extracting(GuardrailViolation::rule)
                .contains(GuardrailRule.RECOMENDACAO);
        assertThat(summary.summary()).isEqualTo(FallbackSummaryBuilder.build(summary.facts()));
        assertThat(summary.attribution()).contains("Fonte: binance");
    }

    @Test
    void deveSubstituirTextoComNumeroInventadoPeloResumoDeterministico() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenReturn("O preço é 99999.");

        MarketSummary summary = service.summarize(1L);

        assertThat(summary.guardrail().status()).isEqualTo(SummaryStatus.FALLBACK);
        assertThat(summary.guardrail().violations()).extracting(GuardrailViolation::rule)
                .contains(GuardrailRule.NUMERO_NAO_FUNDAMENTADO);
        assertThat(summary.summary()).doesNotContain("99999");
    }

    @Test
    void deveRegistrarMetricasDoResumoVerificado() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenReturn("Resumo gerado.");

        service.summarize(1L);

        assertThat(registry.counter("market.summary.generated", "status", "verified").count()).isEqualTo(1.0);
        assertThat(registry.timer("market.llm.request", "outcome", "success").count()).isEqualTo(1L);
    }

    @Test
    void deveRegistrarMetricasDoFallbackEDasViolacoes() {
        stubItemWithHistory();
        when(llm.ask(anyString())).thenReturn("Recomendo comprar agora.");

        service.summarize(1L);

        assertThat(registry.counter("market.summary.generated", "status", "fallback").count()).isEqualTo(1.0);
        assertThat(registry.find("market.guardrail.violations").tag("rule", "recomendacao").counter().count())
                .isGreaterThan(0.0);
    }

    private void stubItemWithHistory() {
        when(watchlist.findById(1L)).thenReturn(Optional.of(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", NOW)));
        QuoteSnapshot snapshot = QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", new Quote(
                "BTCUSDT",
                new BigDecimal("100"),
                new BigDecimal("0.5"),
                new BigDecimal("110"),
                new BigDecimal("90"),
                new BigDecimal("1000"),
                "binance",
                NOW,
                NOW));
        when(snapshots.findByAssetTypeAndSymbolOrderByFetchedAtDesc(
                eq(AssetType.CRYPTO), eq("BTCUSDT"), any(Limit.class))).thenReturn(List.of(snapshot));
        when(events.findByAssetTypeAndSymbolOrderByTriggeredAtDesc(
                eq(AssetType.CRYPTO), eq("BTCUSDT"), any(Limit.class))).thenReturn(List.of());
    }
}