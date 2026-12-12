package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.model.SummaryFacts.AlertFact;

import java.math.BigDecimal;
import java.time.Instant;

public final class SummaryPromptBuilder {

    private static final String UNAVAILABLE = "indisponível";

    private SummaryPromptBuilder() {
    }

    public static String build(SummaryFacts facts) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Você escreve resumos curtos e neutros de mercado em português do Brasil.\n");
        prompt.append("Regras: use somente os dados abaixo; não invente números; não use conhecimento externo; ");
        prompt.append("não faça previsões; não recomende comprar, vender ou manter; ");
        prompt.append("cite a fonte e o horário dos dados; escreva no máximo 5 frases.\n\n");
        prompt.append("Dados:\n");
        prompt.append("Ativo: ").append(facts.symbol()).append(" (").append(label(facts.assetType())).append(")\n");
        prompt.append("Preço: ").append(number(facts.price())).append('\n');
        prompt.append("Variação informada pelo provedor: ").append(percent(facts.changePercent())).append('\n');
        prompt.append("Máxima: ").append(number(facts.high())).append('\n');
        prompt.append("Mínima: ").append(number(facts.low())).append('\n');
        prompt.append("Fonte: ").append(facts.source()).append('\n');
        prompt.append("Horário do dado no provedor (UTC): ").append(time(facts.marketTime())).append('\n');
        prompt.append("Coletado em (UTC): ").append(time(facts.fetchedAt())).append('\n');
        prompt.append("Leituras analisadas: ").append(facts.snapshotCount())
                .append(", desde ").append(time(facts.observedSince())).append('\n');
        prompt.append("Variação observada nas leituras analisadas: ");
        if (facts.observedChangePercent() == null) {
            prompt.append(UNAVAILABLE).append(" (histórico insuficiente)\n");
        } else {
            prompt.append(percent(facts.observedChangePercent())).append('\n');
        }
        if (facts.alerts().isEmpty()) {
            prompt.append("Alertas recentes: nenhum\n");
        } else {
            prompt.append("Alertas recentes:\n");
            for (AlertFact alert : facts.alerts()) {
                prompt.append("- regra de ").append(label(alert.direction()))
                        .append(": variação de ").append(number(alert.changePercent()))
                        .append("% em ").append(alert.windowMinutes())
                        .append(" min, disparada em ").append(time(alert.triggeredAt())).append('\n');
            }
        }
        return prompt.toString();
    }

    private static String number(BigDecimal value) {
        return value == null ? UNAVAILABLE : value.stripTrailingZeros().toPlainString();
    }

    private static String percent(BigDecimal value) {
        return value == null ? UNAVAILABLE : number(value) + "%";
    }

    private static String time(Instant value) {
        return value == null ? UNAVAILABLE : value.toString();
    }

    private static String label(AssetType assetType) {
        return switch (assetType) {
            case CRYPTO -> "criptomoeda";
            case STOCK -> "ação da B3";
        };
    }

    private static String label(AlertDirection direction) {
        return switch (direction) {
            case DROP -> "queda";
            case RISE -> "alta";
            case ANY -> "qualquer direção";
        };
    }
}