package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.config.BrapiProperties;
import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BrapiClient {

    public static final String SOURCE = "brapi";

    private static final Logger log = LoggerFactory.getLogger(BrapiClient.class);

    private final RestClient restClient;
    private final BrapiProperties properties;

    public BrapiClient(@Qualifier("brapiRestClient") RestClient restClient, BrapiProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public BrapiQuote fetchQuote(String ticker) {
        BrapiResponse response;
        try {
            response = restClient.get()
                    .uri("/api/quote/{ticker}", ticker)
                    .headers(headers -> {
                        if (properties.hasToken()) {
                            headers.setBearerAuth(properties.token());
                        }
                    })
                    .retrieve()
                    .body(BrapiResponse.class);
        } catch (HttpStatusCodeException ex) {
            int status = ex.getStatusCode().value();
            if (status == 404) {
                throw new SymbolNotFoundException(SOURCE, ticker);
            }
            if (status == 401 || status == 403) {
                log.warn("A brapi recusou a requisição com status {}: verifique a variável BRAPI_TOKEN", status);
            }
            throw ProviderFailures.fromStatus(SOURCE, ex);
        } catch (ResourceAccessException ex) {
            throw ProviderFailures.fromIo(SOURCE, ex);
        } catch (RestClientException ex) {
            throw ProviderFailures.fromOther(SOURCE, ex);
        }
        if (response == null || response.results() == null || response.results().isEmpty()) {
            throw new SymbolNotFoundException(SOURCE, ticker);
        }
        BrapiQuote quote = response.results().get(0);
        if (quote.regularMarketPrice() == null) {
            throw new MarketDataUnavailableException(SOURCE, "A brapi retornou cotação sem preço para " + ticker);
        }
        return quote;
    }
}