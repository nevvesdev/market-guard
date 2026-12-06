package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.config.CollectorProperties;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class MarketScheduleTest {

    @ParameterizedTest
    @CsvSource({
            "2026-12-07T14:00:00Z,true",
            "2026-12-07T13:00:00Z,true",
            "2026-12-07T12:59:00Z,false",
            "2026-12-07T21:00:00Z,false",
            "2026-12-05T15:00:00Z,false",
            "2026-12-06T15:00:00Z,false"
    })
    void deveInformarSeOPregaoDeAcoesEstaAberto(String instant, boolean expected) {
        MarketSchedule schedule = new MarketSchedule(
                new CollectorProperties(10, 18),
                Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));

        assertThat(schedule.isStockMarketOpen()).isEqualTo(expected);
    }
}