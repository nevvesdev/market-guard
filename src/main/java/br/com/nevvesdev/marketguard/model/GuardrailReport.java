package br.com.nevvesdev.marketguard.model;

import java.util.List;

public record GuardrailReport(SummaryStatus status, List<GuardrailViolation> violations) {
}