package br.com.nevvesdev.marketguard.model;

import java.time.Instant;

public record MarketSummary(
        String summary,
        String attribution,
        GuardrailReport guardrail,
        SummaryFacts facts,
        Instant generatedAt) {
}