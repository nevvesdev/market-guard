package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.config.GuardrailProperties;
import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LengthGuardrail implements Guardrail {

    private final int maxCharacters;

    public LengthGuardrail(GuardrailProperties properties) {
        this.maxCharacters = properties.maxSummaryCharacters();
    }

    @Override
    public List<GuardrailViolation> check(String text, SummaryFacts facts) {
        if (text.length() <= maxCharacters) {
            return List.of();
        }
        return List.of(new GuardrailViolation(
                GuardrailRule.TEXTO_LONGO, text.length() + " caracteres (máximo " + maxCharacters + ")"));
    }
}