package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BinanceClient {

    public static final String SOURCE = "binance";

    private final RestClient restClient;

    public BinanceClient(@Qualifier("binanceRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public BinanceTicker fetchTicker24h(String symbol) {
        BinanceTicker ticker;
        try {
            ticker = restClient.get()
                    .uri("/api/v3/ticker/24hr?symbol={symbol}", symbol)
                    .retrieve()
                    .body(BinanceTicker.class);
        } catch (HttpStatusCodeException ex) {
            if (ex.getStatusCode().value() == 400) {
                throw new SymbolNotFoundException(SOURCE, symbol);
            }
            throw ProviderFailures.fromStatus(SOURCE, ex);
        } catch (ResourceAccessException ex) {
            throw ProviderFailures.fromIo(SOURCE, ex);
        } catch (RestClientException ex) {
            throw ProviderFailures.fromOther(SOURCE, ex);
        }
        if (ticker == null) {
            throw new MarketDataUnavailableException(SOURCE, "O provedor binance retornou uma resposta vazia");
        }
        return ticker;
    }
}