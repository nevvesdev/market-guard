package br.com.nevvesdev.marketguard.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmGatewayPropertiesTest {

    @Test
    void deveAceitarConfiguracaoValida() {
        LlmGatewayProperties properties = new LlmGatewayProperties("http://localhost:8081", Duration.ofSeconds(30));

        assertThat(properties.baseUrl()).isEqualTo("http://localhost:8081");
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void deveRejeitarUrlEmBranco() {
        assertThatThrownBy(() -> new LlmGatewayProperties(" ", Duration.ofSeconds(30)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveRejeitarTimeoutZerado() {
        assertThatThrownBy(() -> new LlmGatewayProperties("http://localhost:8081", Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}