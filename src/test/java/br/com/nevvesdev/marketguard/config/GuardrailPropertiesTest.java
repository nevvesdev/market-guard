package br.com.nevvesdev.marketguard.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GuardrailPropertiesTest {

    @Test
    void deveAceitarLimitePositivo() {
        assertThat(new GuardrailProperties(1200).maxSummaryCharacters()).isEqualTo(1200);
    }

    @Test
    void deveRejeitarLimiteZerado() {
        assertThatThrownBy(() -> new GuardrailProperties(0)).isInstanceOf(IllegalArgumentException.class);
    }
}