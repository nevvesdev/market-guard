package br.com.nevvesdev.marketguard.integration;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import br.com.nevvesdev.marketguard.support.PostgresTestConfig;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "market.collector.enabled=false",
        "market.llm-gateway.read-timeout=3s"})
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class SummaryGatewayHttpTest {

    private static final Instant T0 = Instant.parse("2026-12-05T10:00:00Z");
    private static final String CHAT_PATH = "/api/v1/chat";
    private static final WireMockServer GATEWAY = new WireMockServer(options().dynamicPort());

    static {
        GATEWAY.start();
    }

    @DynamicPropertySource
    static void gatewayProperties(DynamicPropertyRegistry registry) {
        registry.add("market.llm-gateway.base-url", GATEWAY::baseUrl);
    }

    @AfterAll
    static void stopGateway() {
        GATEWAY.stop();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WatchlistRepository watchlist;

    @Autowired
    private QuoteSnapshotRepository snapshots;

    @BeforeEach
    void clean() {
        GATEWAY.resetAll();
        snapshots.deleteAll();
        watchlist.deleteAll();
    }

    @Test
    void deveResumirChamandoOGatewayPorHttpDeVerdade() throws Exception {
        Long id = seed();
        stubChat(okJson("{\"answer\":\"Resumo de teste.\"}"));

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Resumo de teste."))
                .andExpect(jsonPath("$.guardrail.status").value("VERIFIED"));

        GATEWAY.verify(1, postRequestedFor(urlEqualTo(CHAT_PATH))
                .withRequestBody(matchingJsonPath("$.message", containing("Ativo: BTCUSDT"))));
    }

    @Test
    void deveSubstituirRecomendacaoVindaDoGatewayPeloFallback() throws Exception {
        Long id = seed();
        stubChat(okJson("{\"answer\":\"Recomendo comprar agora.\"}"));

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardrail.status").value("FALLBACK"));
    }

    @Test
    void deveRepassarLimiteDoGatewayComRetryAfter() throws Exception {
        Long id = seed();
        stubChat(aResponse().withStatus(429).withHeader("Retry-After", "20"));

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", id))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "20"))
                .andExpect(jsonPath("$.title").value("Limite do gateway de LLM excedido"));
    }

    @Test
    void deveResponder502QuandoOGatewayFalha() throws Exception {
        Long id = seed();
        stubChat(serverError());

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", id))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Gateway de LLM indisponível"));
    }

    @Test
    void deveResponder504QuandoOGatewayDemoraMaisQueOTimeout() throws Exception {
        Long id = seed();
        stubChat(okJson("{\"answer\":\"Resumo de teste.\"}").withFixedDelay(5000));

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", id))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.title").value("Gateway de LLM não respondeu a tempo"));
    }

    @Test
    void deveResponder502QuandoOGatewayRetornaRespostaVazia() throws Exception {
        Long id = seed();
        stubChat(okJson("{\"answer\":\"\"}"));

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", id))
                .andExpect(status().isBadGateway());
    }

    private void stubChat(ResponseDefinitionBuilder response) {
        GATEWAY.stubFor(post(urlEqualTo(CHAT_PATH)).willReturn(response));
    }

    private Long seed() {
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", T0));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", new Quote(
                "BTCUSDT",
                new BigDecimal("100"),
                new BigDecimal("0.5"),
                new BigDecimal("110"),
                new BigDecimal("90"),
                new BigDecimal("1000"),
                "binance",
                T0,
                T0)));
        return item.getId();
    }
}