package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.AlertRuleRepository;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AlertEvaluatorTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");
    private static final Instant REFERENCE_TIME = NOW.minus(Duration.ofMinutes(60));

    private AlertRuleRepository ruleRepository;
    private AlertEventRepository eventRepository;
    private QuoteSnapshotRepository snapshots;
    private AlertNotifier notifier;
    private AlertEvaluator evaluator;

    @BeforeEach
    void setUp() {
        ruleRepository = mock(AlertRuleRepository.class);
        eventRepository = mock(AlertEventRepository.class);
        snapshots = mock(QuoteSnapshotRepository.class);
        notifier = mock(AlertNotifier.class);
        evaluator = new AlertEvaluator(ruleRepository, eventRepository, snapshots, notifier);
        when(eventRepository.save(any(AlertEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void deveDispararQuandoAQuedaAtingeOLimite() {
        stubRules(rule(AlertDirection.DROP, "3", 30));
        stubReference("100");

        List<AlertEvent> fired = evaluator.evaluate(event("96"));

        assertThat(fired).hasSize(1);
        assertThat(fired.get(0).getChangePercent()).isEqualByComparingTo("-4");
        assertThat(fired.get(0).getReferencePrice()).isEqualByComparingTo("100");
        assertThat(fired.get(0).getCurrentPrice()).isEqualByComparingTo("96");
        verify(notifier).send(fired.get(0));
        verify(ruleRepository).save(any(AlertRule.class));
    }

    @Test
    void naoDeveDispararRegraDeQuedaQuandoOPrecoSobe() {
        stubRules(rule(AlertDirection.DROP, "3", 30));
        stubReference("100");

        List<AlertEvent> fired = evaluator.evaluate(event("104"));

        assertThat(fired).isEmpty();
        verifyNoInteractions(notifier);
        verify(ruleRepository, never()).save(any(AlertRule.class));
    }

    @Test
    void deveDispararNoLimiteExatoDeAlta() {
        stubRules(rule(AlertDirection.RISE, "5", 30));
        stubReference("100");

        List<AlertEvent> fired = evaluator.evaluate(event("105"));

        assertThat(fired).hasSize(1);
        assertThat(fired.get(0).getChangePercent()).isEqualByComparingTo("5");
    }

    @Test
    void deveDispararRegraQualquerDirecaoNaQueda() {
        stubRules(rule(AlertDirection.ANY, "3", 30));
        stubReference("100");

        assertThat(evaluator.evaluate(event("95"))).hasSize(1);
    }

    @Test
    void naoDeveDispararDuranteOCooldown() {
        AlertRule rule = rule(AlertDirection.DROP, "3", 30);
        rule.markTriggered(NOW.minus(Duration.ofMinutes(10)));
        stubRules(rule);

        List<AlertEvent> fired = evaluator.evaluate(event("90"));

        assertThat(fired).isEmpty();
        verifyNoInteractions(snapshots, notifier);
    }

    @Test
    void deveDispararDeNovoDepoisDoCooldown() {
        AlertRule rule = rule(AlertDirection.DROP, "3", 30);
        rule.markTriggered(NOW.minus(Duration.ofMinutes(40)));
        stubRules(rule);
        stubReference("100");

        assertThat(evaluator.evaluate(event("90"))).hasSize(1);
    }

    @Test
    void naoDeveAvaliarSemHistoricoSuficienteParaAJanela() {
        stubRules(rule(AlertDirection.DROP, "3", 30));
        when(snapshots.findFirstByAssetTypeAndSymbolAndFetchedAtLessThanEqualOrderByFetchedAtDesc(
                eq(AssetType.CRYPTO), eq("BTCUSDT"), eq(REFERENCE_TIME))).thenReturn(Optional.empty());

        assertThat(evaluator.evaluate(event("50"))).isEmpty();
        verifyNoInteractions(notifier);
    }

    @Test
    void deveIgnorarReferenciaComPrecoZero() {
        stubRules(rule(AlertDirection.ANY, "1", 30));
        stubReference("0");

        assertThat(evaluator.evaluate(event("50"))).isEmpty();
    }

    @Test
    void naoDeveFazerNadaQuandoNaoHaRegras() {
        when(ruleRepository.findByWatchlistItemId(1L)).thenReturn(List.of());

        assertThat(evaluator.evaluate(event("90"))).isEmpty();
        verifyNoInteractions(snapshots, notifier);
    }

    @Test
    void naoDevePropagarFalhasDoAvaliadorParaQuemPublicouOEvento() {
        when(ruleRepository.findByWatchlistItemId(1L)).thenThrow(new IllegalStateException("banco fora"));

        assertThatCode(() -> evaluator.onQuoteCollected(event("90"))).doesNotThrowAnyException();
    }

    private void stubRules(AlertRule... rules) {
        when(ruleRepository.findByWatchlistItemId(1L)).thenReturn(List.of(rules));
    }

    private void stubReference(String price) {
        Quote quote = new Quote("BTCUSDT", new BigDecimal(price), BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE, BigDecimal.ONE, "binance", REFERENCE_TIME, REFERENCE_TIME);
        when(snapshots.findFirstByAssetTypeAndSymbolAndFetchedAtLessThanEqualOrderByFetchedAtDesc(
                eq(AssetType.CRYPTO), eq("BTCUSDT"), eq(REFERENCE_TIME)))
                .thenReturn(Optional.of(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote)));
    }

    private static AlertRule rule(AlertDirection direction, String threshold, int cooldownMinutes) {
        return new AlertRule(1L, direction, new BigDecimal(threshold), 60, cooldownMinutes, NOW.minus(Duration.ofDays(1)));
    }

    private static QuoteCollectedEvent event(String price) {
        return new QuoteCollectedEvent(1L, AssetType.CRYPTO, "BTCUSDT", new BigDecimal(price), NOW);
    }
}