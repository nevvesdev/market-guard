package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.exception.MarketDataRateLimitException;
import br.com.nevvesdev.marketguard.exception.MarketDataTimeoutException;
import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

class BinanceClientTest {

    private static final String BASE_URL = "https://data-api.binance.vision";
    private static final String URL = BASE_URL + "/api/v3/ticker/24hr?symbol=BTCUSDT";

    private static final String PAYLOAD = """
            {
              "symbol": "BTCUSDT",
              "priceChange": "-250.10000000",
              "priceChangePercent": "-0.371",
              "weightedAvgPrice": "67100.12000000",
              "prevClosePrice": "67250.60000000",
              "lastPrice": "67000.50000000",
              "lastQty": "0.00100000",
              "bidPrice": "67000.49000000",
              "askPrice": "67000.50000000",
              "openPrice": "67250.60000000",
              "highPrice": "67800.00000000",
              "lowPrice": "66500.00000000",
              "volume": "15000.12345000",
              "quoteVolume": "1006000000.00000000",
              "openTime": 1796500000000,
              "closeTime": 1796586400000,
              "count": 100
            }
            """;

    private MockRestServiceServer server;
    private BinanceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new BinanceClient(builder.build());
    }

    @Test
    void deveConsultarTickerEMapearCamposRelevantes() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(PAYLOAD, MediaType.APPLICATION_JSON));

        BinanceTicker ticker = client.fetchTicker24h("BTCUSDT");

        assertThat(ticker.symbol()).isEqualTo("BTCUSDT");
        assertThat(ticker.lastPrice()).isEqualTo("67000.50000000");
        assertThat(ticker.priceChangePercent()).isEqualTo("-0.371");
        assertThat(ticker.highPrice()).isEqualTo("67800.00000000");
        assertThat(ticker.lowPrice()).isEqualTo("66500.00000000");
        assertThat(ticker.volume()).isEqualTo("15000.12345000");
        assertThat(ticker.closeTime()).isEqualTo(1796586400000L);
        server.verify();
    }

    @Test
    void deveTraduzirSimboloInvalidoEmAtivoNaoEncontrado() {
        server.expect(requestTo(URL))
                .andRespond(withBadRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":-1121,\"msg\":\"Invalid symbol.\"}"));

        assertThatThrownBy(() -> client.fetchTicker24h("BTCUSDT"))
                .isInstanceOf(SymbolNotFoundException.class);
    }

    @Test
    void deveTraduzirLimiteExcedidoRepassandoRetryAfter() {
        server.expect(requestTo(URL))
                .andRespond(withTooManyRequests().header(HttpHeaders.RETRY_AFTER, "30"));

        assertThatThrownBy(() -> client.fetchTicker24h("BTCUSDT"))
                .isInstanceOfSatisfying(MarketDataRateLimitException.class,
                        ex -> assertThat(ex.retryAfter()).contains(Duration.ofSeconds(30)));
    }

    @Test
    void deveTraduzirErroDoProvedorEmIndisponibilidade() {
        server.expect(requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.fetchTicker24h("BTCUSDT"))
                .isInstanceOf(MarketDataUnavailableException.class);
    }

    @Test
    void deveTraduzirTempoEsgotadoEmTimeout() {
        server.expect(requestTo(URL)).andRespond(request -> {
            throw new SocketTimeoutException("read timed out");
        });

        assertThatThrownBy(() -> client.fetchTicker24h("BTCUSDT"))
                .isInstanceOf(MarketDataTimeoutException.class);
    }
}