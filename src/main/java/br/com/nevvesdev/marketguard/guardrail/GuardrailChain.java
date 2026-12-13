package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class GuardrailChain {

    private final List<Guardrail> guardrails;

    public GuardrailChain(List<Guardrail> guardrails) {
        this.guardrails = List.copyOf(guardrails);
    }

    public List<GuardrailViolation> check(String text, SummaryFacts facts) {
        List<GuardrailViolation> violations = new ArrayList<>();
        for (Guardrail guardrail : guardrails) {
            violations.addAll(guardrail.check(text, facts));
        }
        return List.copyOf(violations);
    }
}