package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.SummaryStatus;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.function.Supplier;

@Component
public class SummaryMetrics {

    private final MeterRegistry registry;

    public SummaryMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordSummary(SummaryStatus status) {
        registry.counter("market.summary.generated", "status", status.name().toLowerCase(Locale.ROOT)).increment();
    }

    public void recordViolation(GuardrailRule rule) {
        registry.counter("market.guardrail.violations", "rule", rule.name().toLowerCase(Locale.ROOT)).increment();
    }

    public String timeLlmCall(Supplier<String> call) {
        Timer.Sample sample = Timer.start(registry);
        String outcome = "success";
        try {
            return call.get();
        } catch (RuntimeException ex) {
            outcome = "error";
            throw ex;
        } finally {
            sample.stop(registry.timer("market.llm.request", "outcome", outcome));
        }
    }
}