package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RecommendationGuardrail implements Guardrail {

    private static final Pattern DISCLAIMER = Pattern.compile(
            "\\bnao\\s+(?:e|constitui|configura|representa|se\\s+trata\\s+de)\\s+(?:uma?\\s+)?"
                    + "(?:recomendacao|aconselhamento|conselho|sugestao|oferta)"
                    + "(?:\\s+de\\s+(?:investimentos?|compra|venda)"
                    + "(?:\\s*(?:,|ou|e)\\s*(?:investimentos?|compra|venda))*)?");

    private static final List<Rule> RULES = List.of(
            rule(GuardrailRule.RECOMENDACAO,
                    "\\b(?:recomend\\w*|aconselh\\w*|sugiro|sugerimos|indico|indicamos)\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\b(?:compre|comprem|comprar|vender|vendam|venda|mantenha|mantenham|segure|aproveite|evite"
                            + "|aguarde|invista|investir|diversifique)\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\b(?:bom|otimo|melhor|excelente|ideal)\\s+momento\\s+(?:para|de)\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\b(?:oportunidade|ponto|sinal)\\s+de\\s+(?:compra|venda|entrada|saida)\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\b(?:vale\\s+a\\s+pena|deveria|devia|convem|devem|deve)\\s+"
                            + "(?:comprar|vender|manter|investir|entrar|sair)\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\b(?:entrar|sair)\\s+(?:na|da|em)\\s+posicao\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\bmanter\\s+(?:a\\s+|sua\\s+)?posicao\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\bstop\\s+(?:loss|gain)\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\b(?:buy|sell|hold)\\b"),
            rule(GuardrailRule.RECOMENDACAO,
                    "\\bpreco[- ]alvo\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\b(?:vai|vao|ira|irao)\\s+(?:subir|cair|valorizar|desvalorizar|disparar|despencar|aumentar"
                            + "|diminuir|continuar|seguir|recuperar|romper|atingir|chegar|ultrapassar|reverter)\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\b(?:deve|devem|tende|tendem|pode|podem|poderia|podera|poderao)\\s+(?:a\\s+)?"
                            + "(?:subir|cair|valorizar|desvalorizar|disparar|despencar|recuperar|continuar|seguir"
                            + "|romper|atingir|chegar|ultrapassar|reverter|aumentar|diminuir)\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\b(?:previsao|previsoes|projecao|projecoes|prognostico|prognosticos)\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\b(?:espera-se|esperamos)\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\b(?:potencial|perspectiva|perspectivas|expectativa|expectativas)\\s+de\\s+"
                            + "(?:alta|queda|valorizacao|desvalorizacao|ganho|ganhos|perda|perdas)\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\b(?:proximo|proximos|proxima|proximas)\\s+"
                            + "(?:dia|dias|semana|semanas|hora|horas|mes|meses|sessao|sessoes)\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\b(?:amanha|provavelmente|futuramente)\\b"),
            rule(GuardrailRule.PREVISAO,
                    "\\bno\\s+futuro\\b"));

    private record Rule(GuardrailRule type, Pattern pattern) {
    }

    private static Rule rule(GuardrailRule type, String regex) {
        return new Rule(type, Pattern.compile(regex));
    }

    @Override
    public List<GuardrailViolation> check(String text, SummaryFacts facts) {
        String normalized = DISCLAIMER.matcher(TextNormalizer.normalize(text)).replaceAll(" ");
        Set<GuardrailViolation> violations = new LinkedHashSet<>();
        for (Rule rule : RULES) {
            Matcher matcher = rule.pattern().matcher(normalized);
            while (matcher.find()) {
                violations.add(new GuardrailViolation(rule.type(), matcher.group().strip()));
            }
        }
        return List.copyOf(violations);
    }
}