package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.support.SummaryFactsFixture;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GuardrailChainTest {

    private final SummaryFacts facts = SummaryFactsFixture.crypto();

    @Test
    void deveReunirAsViolacoesDeTodosOsGuardrails() {
        Guardrail first = (text, summaryFacts) -> List.of(new GuardrailViolation(GuardrailRule.RECOMENDACAO, "a"));
        Guardrail second = (text, summaryFacts) -> List.of(new GuardrailViolation(GuardrailRule.PREVISAO, "b"));
        GuardrailChain chain = new GuardrailChain(List.of(first, second));

        assertThat(chain.check("texto", facts)).extracting(GuardrailViolation::rule)
                .containsExactly(GuardrailRule.RECOMENDACAO, GuardrailRule.PREVISAO);
    }

    @Test
    void deveRetornarListaVaziaQuandoNenhumGuardrailReclama() {
        Guardrail clean = (text, summaryFacts) -> List.of();
        GuardrailChain chain = new GuardrailChain(List.of(clean, clean));

        assertThat(chain.check("texto", facts)).isEmpty();
    }
}