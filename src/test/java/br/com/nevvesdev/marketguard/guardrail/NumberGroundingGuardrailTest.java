package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.support.SummaryFactsFixture;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NumberGroundingGuardrailTest {

    private final NumberGroundingGuardrail guardrail = new NumberGroundingGuardrail();
    private final SummaryFacts facts = SummaryFactsFixture.crypto();

    @Test
    void deveAceitarNumerosExatamenteComoNosFatos() {
        List<GuardrailViolation> violations = guardrail.check(
                "O BTCUSDT está em 67000.5, variação de -0.371%, máxima 67800 e mínima 66500.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveAceitarFormatoNumericoBrasileiro() {
        List<GuardrailViolation> violations = guardrail.check(
                "O preço é de R$ 67.000,50, com máxima de 67.800.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveAceitarArredondamentoDosPercentuais() {
        List<GuardrailViolation> violations = guardrail.check(
                "Variação de 1,23% e de 0,4% no período.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveRejeitarPrecoInventado() {
        List<GuardrailViolation> violations = guardrail.check("O preço é 68000.", facts);

        assertThat(violations).extracting(GuardrailViolation::rule)
                .containsExactly(GuardrailRule.NUMERO_NAO_FUNDAMENTADO);
    }

    @Test
    void deveRejeitarPercentualInventado() {
        List<GuardrailViolation> violations = guardrail.check("Queda de 7% nas últimas leituras.", facts);

        assertThat(violations).extracting(GuardrailViolation::rule)
                .containsExactly(GuardrailRule.NUMERO_NAO_FUNDAMENTADO);
    }

    @Test
    void deveIgnorarDigitosDeTickerERotulos() {
        List<GuardrailViolation> violations = guardrail.check(
                "A ação PETR4, negociada na B3, tem fonte brapi.", SummaryFactsFixture.stock());

        assertThat(violations).isEmpty();
    }

    @Test
    void deveAceitarHorariosDosFatos() {
        List<GuardrailViolation> violations = guardrail.check(
                "Dado de 2026-12-05T19:59:00Z, coletado às 20:00 UTC.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveAceitarHorarioConvertidoParaBrasilia() {
        List<GuardrailViolation> violations = guardrail.check(
                "Coletado às 16:59 no horário de Brasília.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveRejeitarHorarioInventado() {
        List<GuardrailViolation> violations = guardrail.check("Coletado às 21:30.", facts);

        assertThat(violations).extracting(GuardrailViolation::rule)
                .containsExactly(GuardrailRule.DATA_NAO_FUNDAMENTADA);
    }

    @Test
    void deveAceitarDataPorExtensoDosFatos() {
        List<GuardrailViolation> violations = guardrail.check("Dados de 5 de dezembro de 2026.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveAceitarContagensDosFatos() {
        List<GuardrailViolation> violations = guardrail.check("Foram 12 leituras e o alerta de 60 min.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveIgnorarDeslocamentoDeFusoHorario() {
        List<GuardrailViolation> violations = guardrail.check("Horário em UTC-3 (Brasília).", facts);

        assertThat(violations).isEmpty();
    }
}