package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.exception.LlmUnavailableException;
import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.SummaryStatus;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SummaryMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final SummaryMetrics metrics = new SummaryMetrics(registry);

    @Test
    void deveContarResumosPorStatus() {
        metrics.recordSummary(SummaryStatus.VERIFIED);
        metrics.recordSummary(SummaryStatus.VERIFIED);
        metrics.recordSummary(SummaryStatus.FALLBACK);

        assertThat(registry.counter("market.summary.generated", "status", "verified").count()).isEqualTo(2.0);
        assertThat(registry.counter("market.summary.generated", "status", "fallback").count()).isEqualTo(1.0);
    }

    @Test
    void deveContarViolacoesPorRegra() {
        metrics.recordViolation(GuardrailRule.RECOMENDACAO);

        assertThat(registry.counter("market.guardrail.violations", "rule", "recomendacao").count())
                .isEqualTo(1.0);
    }

    @Test
    void deveMedirChamadaBemSucedida() {
        String result = metrics.timeLlmCall(() -> "ok");

        assertThat(result).isEqualTo("ok");
        assertThat(registry.timer("market.llm.request", "outcome", "success").count()).isEqualTo(1L);
    }

    @Test
    void deveMedirChamadaComFalhaERelancar() {
        assertThatThrownBy(() -> metrics.timeLlmCall(() -> {
            throw new LlmUnavailableException("fora do ar");
        })).isInstanceOf(LlmUnavailableException.class);

        assertThat(registry.timer("market.llm.request", "outcome", "error").count()).isEqualTo(1L);
    }
}