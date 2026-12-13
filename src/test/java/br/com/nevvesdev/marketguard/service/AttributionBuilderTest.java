package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.support.SummaryFactsFixture;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AttributionBuilderTest {

    @Test
    void deveCitarFonteEHorarios() {
        String attribution = AttributionBuilder.build(SummaryFactsFixture.crypto());

        assertThat(attribution).isEqualTo(
                "Fonte: binance. Dado do provedor em 2026-12-05T19:59:00Z (UTC). Coletado em 2026-12-05T20:00:00Z (UTC).");
    }

    @Test
    void deveIndicarHorarioIndisponivel() {
        SummaryFacts facts = new SummaryFacts(
                "BTCUSDT", AssetType.CRYPTO, new BigDecimal("100"), new BigDecimal("0.5"),
                new BigDecimal("110"), new BigDecimal("90"), "binance", null, null, 1, null, null, List.of());

        assertThat(AttributionBuilder.build(facts)).contains("Dado do provedor em indisponível (UTC)");
    }
}