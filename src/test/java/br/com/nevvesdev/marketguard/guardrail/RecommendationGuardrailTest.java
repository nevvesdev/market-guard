package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.support.SummaryFactsFixture;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationGuardrailTest {

    private final RecommendationGuardrail guardrail = new RecommendationGuardrail();
    private final SummaryFacts facts = SummaryFactsFixture.crypto();

    @Test
    void devePermitirTextoNeutro() {
        List<GuardrailViolation> violations = guardrail.check(
                "O BTCUSDT está em 67000.5, segundo a binance, com queda de 4% em 60 minutos.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveBloquearRecomendacaoExplicita() {
        List<GuardrailViolation> violations = guardrail.check("Recomendo comprar BTCUSDT agora.", facts);

        assertThat(violations).extracting(GuardrailViolation::rule).contains(GuardrailRule.RECOMENDACAO);
    }

    @Test
    void deveBloquearPrevisaoComVerboNoFuturo() {
        List<GuardrailViolation> violations = guardrail.check("O preço vai subir nos próximos dias.", facts);

        assertThat(violations).extracting(GuardrailViolation::rule).contains(GuardrailRule.PREVISAO);
    }

    @Test
    void deveBloquearPrevisaoComVerboModal() {
        List<GuardrailViolation> violations = guardrail.check("O ativo pode cair amanhã.", facts);

        assertThat(violations).extracting(GuardrailViolation::rule).contains(GuardrailRule.PREVISAO);
    }

    @Test
    void devePermitirAvisoDeQueNaoEUmaRecomendacao() {
        List<GuardrailViolation> violations = guardrail.check(
                "Este resumo não é uma recomendação de compra ou venda.", facts);

        assertThat(violations).isEmpty();
    }

    @Test
    void deveBloquearConselhoMesmoDepoisDeUmAviso() {
        List<GuardrailViolation> violations = guardrail.check(
                "Não é uma recomendação, mas compre agora.", facts);

        assertThat(violations).extracting(GuardrailViolation::rule).contains(GuardrailRule.RECOMENDACAO);
    }

    @Test
    void deveIgnorarAcentosECaixaAoBloquear() {
        List<GuardrailViolation> violations = guardrail.check("RECOMENDAÇÃO: COMPRE AGORA", facts);

        assertThat(violations).extracting(GuardrailViolation::rule).contains(GuardrailRule.RECOMENDACAO);
    }

    @Test
    void devePermitirPalavrasProximasQueNaoSaoConselho() {
        List<GuardrailViolation> violations = guardrail.check(
                "A queda de 4% em 60 min disparou o alerta de queda.", facts);

        assertThat(violations).isEmpty();
    }
}