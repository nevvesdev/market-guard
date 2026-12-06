package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.client.BinanceClient;
import br.com.nevvesdev.marketguard.client.BinanceTicker;
import br.com.nevvesdev.marketguard.model.Quote;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class CryptoQuoteService {

    private final BinanceClient binanceClient;
    private final Clock clock;

    public CryptoQuoteService(BinanceClient binanceClient, Clock clock) {
        this.binanceClient = binanceClient;
        this.clock = clock;
    }

    public Quote getQuote(String symbol) {
        BinanceTicker ticker = binanceClient.fetchTicker24h(symbol.toUpperCase(Locale.ROOT));
        return new Quote(
                ticker.symbol(),
                new BigDecimal(ticker.lastPrice()),
                new BigDecimal(ticker.priceChangePercent()),
                new BigDecimal(ticker.highPrice()),
                new BigDecimal(ticker.lowPrice()),
                new BigDecimal(ticker.volume()),
                BinanceClient.SOURCE,
                Instant.ofEpochMilli(ticker.closeTime()),
                Instant.now(clock));
    }
}