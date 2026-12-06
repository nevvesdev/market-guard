package br.com.nevvesdev.marketguard.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AssetTypeTest {

    @Test
    void deveAceitarParDeCriptoValido() {
        assertThat(AssetType.CRYPTO.accepts("BTCUSDT")).isTrue();
    }

    @Test
    void deveRejeitarParDeCriptoCurto() {
        assertThat(AssetType.CRYPTO.accepts("AB")).isFalse();
    }

    @Test
    void deveAceitarTickerDaB3() {
        assertThat(AssetType.STOCK.accepts("PETR4")).isTrue();
    }

    @Test
    void deveRejeitarTickerNumerico() {
        assertThat(AssetType.STOCK.accepts("12345")).isFalse();
    }
}