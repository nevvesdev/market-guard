package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.client.BrapiClient;
import br.com.nevvesdev.marketguard.client.BrapiQuote;
import br.com.nevvesdev.marketguard.model.Quote;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class StockQuoteService {

    private final BrapiClient brapiClient;
    private final Clock clock;

    public StockQuoteService(BrapiClient brapiClient, Clock clock) {
        this.brapiClient = brapiClient;
        this.clock = clock;
    }

    public Quote getQuote(String ticker) {
        BrapiQuote quote = brapiClient.fetchQuote(ticker.toUpperCase(Locale.ROOT));
        return new Quote(
                quote.symbol(),
                quote.regularMarketPrice(),
                quote.regularMarketChangePercent(),
                quote.regularMarketDayHigh(),
                quote.regularMarketDayLow(),
                quote.regularMarketVolume(),
                BrapiClient.SOURCE,
                quote.regularMarketTime(),
                Instant.now(clock));
    }
}