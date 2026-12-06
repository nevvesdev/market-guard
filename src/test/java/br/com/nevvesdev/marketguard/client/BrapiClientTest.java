package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.config.BrapiProperties;
import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

class BrapiClientTest {

    private static final String BASE_URL = "https://brapi.dev";
    private static final String URL = BASE_URL + "/api/quote/PETR4";

    private static final String PAYLOAD = """
            {
              "results": [
                {
                  "symbol": "PETR4",
                  "shortName": "PETROBRAS PN",
                  "currency": "BRL",
                  "regularMarketPrice": 38.5,
                  "regularMarketDayHigh": 39.0,
                  "regularMarketDayLow": 38.2,
                  "regularMarketChange": 0.3,
                  "regularMarketChangePercent": 0.78,
                  "regularMarketVolume": 42858200,
                  "regularMarketTime": "2026-12-05T20:07:36.000Z"
                }
              ],
              "requestedAt": "2026-12-05T20:10:00.000Z",
              "took": "0ms"
            }
            """;

    private MockRestServiceServer server;

    private BrapiClient clientWith(String token) {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        return new BrapiClient(builder.build(), new BrapiProperties(BASE_URL, token));
    }

    @Test
    void deveConsultarCotacaoEMapearCamposRelevantes() {
        BrapiClient client = clientWith("");
        server.expect(requestTo(URL))
                .andRespond(withSuccess(PAYLOAD, MediaType.APPLICATION_JSON));

        BrapiQuote quote = client.fetchQuote("PETR4");

        assertThat(quote.symbol()).isEqualTo("PETR4");
        assertThat(quote.regularMarketPrice()).isEqualByComparingTo("38.5");
        assertThat(quote.regularMarketChangePercent()).isEqualByComparingTo("0.78");
        assertThat(quote.regularMarketDayHigh()).isEqualByComparingTo("39.0");
        assertThat(quote.regularMarketDayLow()).isEqualByComparingTo("38.2");
        assertThat(quote.regularMarketVolume()).isEqualByComparingTo("42858200");
        assertThat(quote.regularMarketTime()).isEqualTo(Instant.parse("2026-12-05T20:07:36Z"));
        server.verify();
    }

    @Test
    void deveEnviarTokenQuandoConfigurado() {
        BrapiClient client = clientWith("token-de-teste");
        server.expect(requestTo(URL))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-de-teste"))
                .andRespond(withSuccess(PAYLOAD, MediaType.APPLICATION_JSON));

        client.fetchQuote("PETR4");

        server.verify();
    }

    @Test
    void naoDeveEnviarAutorizacaoQuandoTokenVazio() {
        BrapiClient client = clientWith("");
        server.expect(requestTo(URL))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(withSuccess(PAYLOAD, MediaType.APPLICATION_JSON));

        client.fetchQuote("PETR4");

        server.verify();
    }

    @Test
    void deveTraduzir404EmAtivoNaoEncontrado() {
        BrapiClient client = clientWith("");
        server.expect(requestTo(URL)).andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.fetchQuote("PETR4"))
                .isInstanceOf(SymbolNotFoundException.class);
    }

    @Test
    void deveTratarListaVaziaComoAtivoNaoEncontrado() {
        BrapiClient client = clientWith("");
        server.expect(requestTo(URL))
                .andRespond(withSuccess("{\"results\":[]}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.fetchQuote("PETR4"))
                .isInstanceOf(SymbolNotFoundException.class);
    }

    @Test
    void deveTraduzir401EmIndisponibilidade() {
        BrapiClient client = clientWith("");
        server.expect(requestTo(URL)).andRespond(withUnauthorizedRequest());

        assertThatThrownBy(() -> client.fetchQuote("PETR4"))
                .isInstanceOf(MarketDataUnavailableException.class);
    }
}