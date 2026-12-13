package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.model.SummaryFacts;

public final class AttributionBuilder {

    private AttributionBuilder() {
    }

    public static String build(SummaryFacts facts) {
        return "Fonte: " + facts.source()
                + ". Dado do provedor em " + SummaryPromptBuilder.time(facts.marketTime())
                + " (UTC). Coletado em " + SummaryPromptBuilder.time(facts.fetchedAt()) + " (UTC).";
    }
}