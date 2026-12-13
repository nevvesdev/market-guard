package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.config.GuardrailProperties;
import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.support.SummaryFactsFixture;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LengthGuardrailTest {

    private final LengthGuardrail guardrail = new LengthGuardrail(new GuardrailProperties(20));
    private final SummaryFacts facts = SummaryFactsFixture.crypto();

    @Test
    void devePermitirTextoDentroDoLimite() {
        assertThat(guardrail.check("texto curto", facts)).isEmpty();
    }

    @Test
    void deveBloquearTextoAcimaDoLimite() {
        List<GuardrailViolation> violations = guardrail.check("x".repeat(21), facts);

        assertThat(violations).extracting(GuardrailViolation::rule).containsExactly(GuardrailRule.TEXTO_LONGO);
    }
}