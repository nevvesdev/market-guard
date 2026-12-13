package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;

import java.util.List;

@FunctionalInterface
public interface Guardrail {

    List<GuardrailViolation> check(String text, SummaryFacts facts);
}