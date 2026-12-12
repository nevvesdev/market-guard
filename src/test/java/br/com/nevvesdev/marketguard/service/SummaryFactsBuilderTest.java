package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SummaryFactsBuilderTest {

    private static final Instant T0 = Instant.parse("2026-12-05T10:00:00Z");
    private static final WatchlistItem ITEM = new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", T0);

    @Test
    void deveUsarALeituraMaisRecenteParaOsCamposAtuais() {
        List<QuoteSnapshot> history = List.of(snapshot("104", 10), snapshot("102", 5), snapshot("100", 0));

        SummaryFacts facts = SummaryFactsBuilder.build(ITEM, history, List.of());

        assertThat(facts.symbol()).isEqualTo("BTCUSDT");
        assertThat(facts.assetType()).isEqualTo(AssetType.CRYPTO);
        assertThat(facts.price()).isEqualByComparingTo("104");
        assertThat(facts.changePercent()).isEqualByComparingTo("0.5");
        assertThat(facts.source()).isEqualTo("binance");
        assertThat(facts.fetchedAt()).isEqualTo(T0.plus(Duration.ofMinutes(10)));
    }

    @Test
    void deveCalcularAVariacaoObservadaDaLeituraMaisAntigaAMaisRecente() {
        List<QuoteSnapshot> history = List.of(snapshot("104", 10), snapshot("102", 5), snapshot("100", 0));

        SummaryFacts facts = SummaryFactsBuilder.build(ITEM, history, List.of());

        assertThat(facts.observedChangePercent()).isEqualByComparingTo("4");
        assertThat(facts.snapshotCount()).isEqualTo(3);
        assertThat(facts.observedSince()).isEqualTo(T0);
    }

    @Test
    void deveInformarVariacaoNulaComUmaUnicaLeitura() {
        SummaryFacts facts = SummaryFactsBuilder.build(ITEM, List.of(snapshot("104", 10)), List.of());

        assertThat(facts.observedChangePercent()).isNull();
        assertThat(facts.snapshotCount()).isEqualTo(1);
    }

    @Test
    void deveInformarVariacaoNulaQuandoOPrecoMaisAntigoEZero() {
        List<QuoteSnapshot> history = List.of(snapshot("104", 10), snapshot("0", 0));

        SummaryFacts facts = SummaryFactsBuilder.build(ITEM, history, List.of());

        assertThat(facts.observedChangePercent()).isNull();
    }

    @Test
    void deveMapearOsAlertasRecentes() {
        AlertRule rule = new AlertRule(1L, AlertDirection.DROP, new BigDecimal("3"), 60, 30, T0);
        Instant triggeredAt = T0.plus(Duration.ofMinutes(8));
        AlertEvent alert = AlertEvent.of(
                rule,
                new QuoteCollectedEvent(1L, AssetType.CRYPTO, "BTCUSDT", new BigDecimal("96"), triggeredAt),
                new BigDecimal("100"),
                new BigDecimal("-4"));

        SummaryFacts facts = SummaryFactsBuilder.build(ITEM, List.of(snapshot("96", 8)), List.of(alert));

        assertThat(facts.alerts()).hasSize(1);
        assertThat(facts.alerts().get(0).direction()).isEqualTo(AlertDirection.DROP);
        assertThat(facts.alerts().get(0).windowMinutes()).isEqualTo(60);
        assertThat(facts.alerts().get(0).changePercent()).isEqualByComparingTo("-4");
        assertThat(facts.alerts().get(0).triggeredAt()).isEqualTo(triggeredAt);
    }

    private static QuoteSnapshot snapshot(String price, int minutesAfterStart) {
        Instant at = T0.plus(Duration.ofMinutes(minutesAfterStart));
        return QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", new Quote(
                "BTCUSDT",
                new BigDecimal(price),
                new BigDecimal("0.5"),
                new BigDecimal("110"),
                new BigDecimal("90"),
                new BigDecimal("1000"),
                "binance",
                at,
                at));
    }
}