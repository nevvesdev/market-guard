package br.com.nevvesdev.marketguard.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpPropertiesTest {

    @Test
    void deveAceitarTimeoutsPositivos() {
        HttpProperties properties = new HttpProperties(Duration.ofSeconds(2), Duration.ofSeconds(5));

        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(2));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void deveRejeitarTimeoutDeConexaoZerado() {
        assertThatThrownBy(() -> new HttpProperties(Duration.ZERO, Duration.ofSeconds(5)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveRejeitarTimeoutDeLeituraNegativo() {
        assertThatThrownBy(() -> new HttpProperties(Duration.ofSeconds(2), Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}