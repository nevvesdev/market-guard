package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.client.BinanceClient;
import br.com.nevvesdev.marketguard.client.BinanceTicker;
import br.com.nevvesdev.marketguard.model.Quote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CryptoQuoteServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");
    private static final long CLOSE_TIME = 1796586400000L;

    private BinanceClient binanceClient;
    private CryptoQuoteService service;

    @BeforeEach
    void setUp() {
        binanceClient = mock(BinanceClient.class);
        service = new CryptoQuoteService(binanceClient, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void deveConverterTickerEmCotacaoComFonteEHorarios() {
        when(binanceClient.fetchTicker24h("BTCUSDT")).thenReturn(new BinanceTicker(
                "BTCUSDT", "67000.50000000", "-0.371", "67800.00000000", "66500.00000000", "15000.12345000", CLOSE_TIME));

        Quote quote = service.getQuote("BTCUSDT");

        assertThat(quote.symbol()).isEqualTo("BTCUSDT");
        assertThat(quote.price()).isEqualByComparingTo("67000.50");
        assertThat(quote.changePercent()).isEqualByComparingTo("-0.371");
        assertThat(quote.high()).isEqualByComparingTo("67800");
        assertThat(quote.low()).isEqualByComparingTo("66500");
        assertThat(quote.volume()).isEqualByComparingTo("15000.12345");
        assertThat(quote.source()).isEqualTo("binance");
        assertThat(quote.marketTime()).isEqualTo(Instant.ofEpochMilli(CLOSE_TIME));
        assertThat(quote.fetchedAt()).isEqualTo(NOW);
    }

    @Test
    void deveNormalizarSimboloParaMaiusculas() {
        when(binanceClient.fetchTicker24h("ETHUSDT")).thenReturn(new BinanceTicker(
                "ETHUSDT", "3500", "1.5", "3600", "3400", "1000", CLOSE_TIME));

        service.getQuote("ethusdt");

        verify(binanceClient).fetchTicker24h("ETHUSDT");
    }
}