package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.client.BrapiClient;
import br.com.nevvesdev.marketguard.client.BrapiQuote;
import br.com.nevvesdev.marketguard.model.Quote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StockQuoteServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:10:00Z");
    private static final Instant MARKET_TIME = Instant.parse("2026-12-05T20:07:36Z");

    private BrapiClient brapiClient;
    private StockQuoteService service;

    @BeforeEach
    void setUp() {
        brapiClient = mock(BrapiClient.class);
        service = new StockQuoteService(brapiClient, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void deveConverterCotacaoComFonteEHorarios() {
        when(brapiClient.fetchQuote("PETR4")).thenReturn(new BrapiQuote(
                "PETR4", new BigDecimal("38.5"), new BigDecimal("0.78"), new BigDecimal("39.0"),
                new BigDecimal("38.2"), new BigDecimal("42858200"), MARKET_TIME));

        Quote quote = service.getQuote("PETR4");

        assertThat(quote.symbol()).isEqualTo("PETR4");
        assertThat(quote.price()).isEqualByComparingTo("38.5");
        assertThat(quote.changePercent()).isEqualByComparingTo("0.78");
        assertThat(quote.high()).isEqualByComparingTo("39.0");
        assertThat(quote.low()).isEqualByComparingTo("38.2");
        assertThat(quote.volume()).isEqualByComparingTo("42858200");
        assertThat(quote.source()).isEqualTo("brapi");
        assertThat(quote.marketTime()).isEqualTo(MARKET_TIME);
        assertThat(quote.fetchedAt()).isEqualTo(NOW);
    }

    @Test
    void deveNormalizarTickerParaMaiusculas() {
        when(brapiClient.fetchQuote("VALE3")).thenReturn(new BrapiQuote(
                "VALE3", BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, MARKET_TIME));

        service.getQuote("vale3");

        verify(brapiClient).fetchQuote("VALE3");
    }
}