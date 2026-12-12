package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.model.SummaryFacts.AlertFact;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SummaryPromptBuilderTest {

    private static final Instant MARKET_TIME = Instant.parse("2026-12-05T19:59:00Z");
    private static final Instant FETCHED_AT = Instant.parse("2026-12-05T20:00:00Z");
    private static final Instant SINCE = Instant.parse("2026-12-05T10:00:00Z");

    @Test
    void deveConterAsRegrasDeNeutralidade() {
        String prompt = SummaryPromptBuilder.build(facts(new BigDecimal("1.2345"), List.of()));

        assertThat(prompt).contains("use somente os dados abaixo");
        assertThat(prompt).contains("não recomende comprar, vender ou manter");
        assertThat(prompt).contains("não faça previsões");
        assertThat(prompt).contains("no máximo 5 frases");
    }

    @Test
    void deveIncluirPrecoFonteEHorariosSemZerosSobrando() {
        String prompt = SummaryPromptBuilder.build(facts(new BigDecimal("1.2345"), List.of()));

        assertThat(prompt).contains("Ativo: BTCUSDT (criptomoeda)");
        assertThat(prompt).contains("Preço: 67000.5\n");
        assertThat(prompt).contains("Fonte: binance");
        assertThat(prompt).contains("Horário do dado no provedor (UTC): 2026-12-05T19:59:00Z");
        assertThat(prompt).contains("Coletado em (UTC): 2026-12-05T20:00:00Z");
        assertThat(prompt).contains("Variação observada nas leituras analisadas: 1.2345%");
    }

    @Test
    void deveIndicarAusenciaDeAlertas() {
        String prompt = SummaryPromptBuilder.build(facts(new BigDecimal("1.2345"), List.of()));

        assertThat(prompt).contains("Alertas recentes: nenhum");
    }

    @Test
    void deveListarOsAlertas() {
        AlertFact alert = new AlertFact(AlertDirection.DROP, 60, new BigDecimal("-4.0000"), FETCHED_AT);

        String prompt = SummaryPromptBuilder.build(facts(new BigDecimal("1.2345"), List.of(alert)));

        assertThat(prompt).contains("Alertas recentes:\n");
        assertThat(prompt).contains("regra de queda: variação de -4% em 60 min, disparada em 2026-12-05T20:00:00Z");
    }

    @Test
    void deveIndicarHistoricoInsuficiente() {
        String prompt = SummaryPromptBuilder.build(facts(null, List.of()));

        assertThat(prompt).contains("indisponível (histórico insuficiente)");
    }

    @Test
    void deveManterOPromptAbaixoDoLimiteDoGateway() {
        AlertFact alert = new AlertFact(AlertDirection.ANY, 1440, new BigDecimal("-12345678.1234"), FETCHED_AT);
        List<AlertFact> alerts = Collections.nCopies(5, alert);

        String prompt = SummaryPromptBuilder.build(facts(new BigDecimal("1.2345"), alerts));

        assertThat(prompt.length()).isLessThan(4000);
    }

    private static SummaryFacts facts(BigDecimal observedChange, List<AlertFact> alerts) {
        return new SummaryFacts(
                "BTCUSDT",
                AssetType.CRYPTO,
                new BigDecimal("67000.50000000"),
                new BigDecimal("-0.371"),
                new BigDecimal("67800"),
                new BigDecimal("66500"),
                "binance",
                MARKET_TIME,
                FETCHED_AT,
                12,
                SINCE,
                observedChange,
                alerts);
    }
}