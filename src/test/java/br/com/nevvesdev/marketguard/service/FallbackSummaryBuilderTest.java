package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.config.GuardrailProperties;
import br.com.nevvesdev.marketguard.guardrail.GuardrailChain;
import br.com.nevvesdev.marketguard.guardrail.LengthGuardrail;
import br.com.nevvesdev.marketguard.guardrail.NumberGroundingGuardrail;
import br.com.nevvesdev.marketguard.guardrail.RecommendationGuardrail;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.support.SummaryFactsFixture;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FallbackSummaryBuilderTest {

    @Test
    void deveConterOsFatosPrincipais() {
        String text = FallbackSummaryBuilder.build(SummaryFactsFixture.crypto());

        assertThat(text)
                .contains("BTCUSDT (criptomoeda)")
                .contains("último preço 67000.5")
                .contains("variação informada pelo provedor de -0.371%")
                .contains("Máxima de 67800")
                .contains("mínima de 66500")
                .contains("12 leituras analisadas desde 2026-12-05T10:00:00Z")
                .contains("variação observada foi de 1.2345%")
                .contains("Alertas recentes: 1.");
    }

    @Test
    void deveIndicarHistoricoInsuficienteESemAlertas() {
        String text = FallbackSummaryBuilder.build(SummaryFactsFixture.cryptoWithoutHistory());

        assertThat(text)
                .contains("Ainda não há histórico suficiente")
                .contains("Nenhum alerta recente.");
    }

    @Test
    void devePassarNosProprioGuardrails() {
        GuardrailChain chain = new GuardrailChain(List.of(
                new RecommendationGuardrail(),
                new NumberGroundingGuardrail(),
                new LengthGuardrail(new GuardrailProperties(1200))));
        SummaryFacts withAlerts = SummaryFactsFixture.crypto();
        SummaryFacts withoutHistory = SummaryFactsFixture.cryptoWithoutHistory();

        assertThat(chain.check(FallbackSummaryBuilder.build(withAlerts), withAlerts)).isEmpty();
        assertThat(chain.check(FallbackSummaryBuilder.build(withoutHistory), withoutHistory)).isEmpty();
    }
}