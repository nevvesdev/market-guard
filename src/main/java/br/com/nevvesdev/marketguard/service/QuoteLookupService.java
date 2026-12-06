package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import org.springframework.stereotype.Service;

@Service
public class QuoteLookupService {

    private final CryptoQuoteService cryptoQuoteService;
    private final StockQuoteService stockQuoteService;

    public QuoteLookupService(CryptoQuoteService cryptoQuoteService, StockQuoteService stockQuoteService) {
        this.cryptoQuoteService = cryptoQuoteService;
        this.stockQuoteService = stockQuoteService;
    }

    public Quote lookup(AssetType assetType, String symbol) {
        return switch (assetType) {
            case CRYPTO -> cryptoQuoteService.getQuote(symbol);
            case STOCK -> stockQuoteService.getQuote(symbol);
        };
    }
}