package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.model.SummaryFacts;

public final class FallbackSummaryBuilder {

    private FallbackSummaryBuilder() {
    }

    public static String build(SummaryFacts facts) {
        StringBuilder text = new StringBuilder();
        text.append(facts.symbol()).append(" (").append(SummaryPromptBuilder.label(facts.assetType())).append("): ");
        text.append("último preço ").append(SummaryPromptBuilder.number(facts.price()));
        text.append(", variação informada pelo provedor de ")
                .append(SummaryPromptBuilder.percent(facts.changePercent())).append(". ");
        text.append("Máxima de ").append(SummaryPromptBuilder.number(facts.high()))
                .append(" e mínima de ").append(SummaryPromptBuilder.number(facts.low())).append(". ");
        if (facts.observedChangePercent() == null) {
            text.append("Ainda não há histórico suficiente para calcular a variação observada. ");
        } else {
            text.append("Nas ").append(facts.snapshotCount()).append(" leituras analisadas desde ")
                    .append(SummaryPromptBuilder.time(facts.observedSince()))
                    .append(", a variação observada foi de ")
                    .append(SummaryPromptBuilder.percent(facts.observedChangePercent())).append(". ");
        }
        if (facts.alerts().isEmpty()) {
            text.append("Nenhum alerta recente.");
        } else {
            text.append("Alertas recentes: ").append(facts.alerts().size()).append('.');
        }
        return text.toString().strip();
    }
}