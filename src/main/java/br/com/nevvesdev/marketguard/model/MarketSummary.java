package br.com.nevvesdev.marketguard.model;

import java.time.Instant;

public record MarketSummary(String summary, SummaryFacts facts, Instant generatedAt) {
}