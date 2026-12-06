package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.config.BinanceProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BinanceClient {

    private final RestClient restClient;

    public BinanceClient(RestClient.Builder builder, BinanceProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    public BinanceTicker fetchTicker24h(String symbol) {
        return restClient.get()
                .uri("/api/v3/ticker/24hr?symbol={symbol}", symbol)
                .retrieve()
                .body(BinanceTicker.class);
    }
}