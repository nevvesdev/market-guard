package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.exception.LlmRateLimitException;
import br.com.nevvesdev.marketguard.exception.LlmTimeoutException;
import br.com.nevvesdev.marketguard.exception.LlmUnavailableException;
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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

class LlmGatewayClientTest {

    private static final String BASE_URL = "http://localhost:8081";
    private static final String URL = BASE_URL + "/api/v1/chat";

    private MockRestServiceServer server;
    private LlmGatewayClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new LlmGatewayClient(builder.build());
    }

    @Test
    void deveEnviarAMensagemERetornarARespostaSemEspacos() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.message").value("oi"))
                .andRespond(withSuccess("{\"answer\":\"  olá  \"}", MediaType.APPLICATION_JSON));

        assertThat(client.ask("oi")).isEqualTo("olá");
        server.verify();
    }

    @Test
    void deveTraduzirLimiteExcedidoRepassandoRetryAfter() {
        server.expect(requestTo(URL))
                .andRespond(withTooManyRequests().header(HttpHeaders.RETRY_AFTER, "20"));

        assertThatThrownBy(() -> client.ask("oi"))
                .isInstanceOfSatisfying(LlmRateLimitException.class,
                        ex -> assertThat(ex.retryAfter()).contains(Duration.ofSeconds(20)));
    }

    @Test
    void deveTraduzirErroDoGatewayEmIndisponibilidade() {
        server.expect(requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.ask("oi")).isInstanceOf(LlmUnavailableException.class);
    }

    @Test
    void deveTraduzirRequisicaoRecusadaEmIndisponibilidade() {
        server.expect(requestTo(URL)).andRespond(withBadRequest());

        assertThatThrownBy(() -> client.ask("oi")).isInstanceOf(LlmUnavailableException.class);
    }

    @Test
    void deveTraduzirTempoEsgotadoEmTimeout() {
        server.expect(requestTo(URL)).andRespond(request -> {
            throw new SocketTimeoutException("read timed out");
        });

        assertThatThrownBy(() -> client.ask("oi")).isInstanceOf(LlmTimeoutException.class);
    }

    @Test
    void deveRejeitarRespostaEmBranco() {
        server.expect(requestTo(URL))
                .andRespond(withSuccess("{\"answer\":\"  \"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.ask("oi")).isInstanceOf(LlmUnavailableException.class);
    }
}