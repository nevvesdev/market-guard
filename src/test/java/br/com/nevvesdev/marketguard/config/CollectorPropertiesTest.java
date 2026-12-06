package br.com.nevvesdev.marketguard.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CollectorPropertiesTest {

    @Test
    void deveAceitarJanelaValida() {
        CollectorProperties properties = new CollectorProperties(10, 18);

        assertThat(properties.stockOpenHour()).isEqualTo(10);
        assertThat(properties.stockCloseHour()).isEqualTo(18);
    }

    @Test
    void deveRejeitarAberturaDepoisDoFechamento() {
        assertThatThrownBy(() -> new CollectorProperties(18, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }
}