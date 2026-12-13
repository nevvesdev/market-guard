package br.com.nevvesdev.marketguard.integration;

import br.com.nevvesdev.marketguard.client.LlmGatewayClient;
import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.AlertRuleRepository;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import br.com.nevvesdev.marketguard.support.PostgresTestConfig;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "market.collector.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class SummaryFlowTest {

    private static final Instant T0 = Instant.parse("2026-12-05T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-05T10:05:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WatchlistRepository watchlist;

    @Autowired
    private QuoteSnapshotRepository snapshots;

    @Autowired
    private AlertRuleRepository rules;

    @Autowired
    private AlertEventRepository events;

    @MockitoBean
    private LlmGatewayClient llm;

    @BeforeEach
    void clean() {
        snapshots.deleteAll();
        watchlist.deleteAll();
    }

    @Test
    void deveResumirComFatosDoBancoEEnviarOPromptAoGateway() throws Exception {
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", T0));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("100", T0)));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("105", T1)));
        AlertRule rule = rules.save(new AlertRule(item.getId(), AlertDirection.DROP, new BigDecimal("3"), 60, 30, T0));
        events.save(AlertEvent.of(
                rule,
                new QuoteCollectedEvent(item.getId(), AssetType.CRYPTO, "BTCUSDT", new BigDecimal("96"), T1),
                new BigDecimal("100"),
                new BigDecimal("-4")));
        when(llm.ask(anyString())).thenReturn("Resumo de teste.");

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", item.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Resumo de teste."))
                .andExpect(jsonPath("$.facts.symbol").value("BTCUSDT"))
                .andExpect(jsonPath("$.facts.snapshotCount").value(2))
                .andExpect(jsonPath("$.facts.observedChangePercent").value(5.0))
                .andExpect(jsonPath("$.facts.alerts.length()").value(1))
                .andExpect(jsonPath("$.guardrail.status").value("VERIFIED"));

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(llm).ask(captor.capture());
        assertThat(captor.getValue())
                .contains("Ativo: BTCUSDT")
                .contains("Preço: 105")
                .contains("Alertas recentes:")
                .contains("regra de queda");

    }

    @Test
    void deveResponder409QuandoOItemNaoTemCotacoes() throws Exception {
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "ETHUSDT", T0));

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", item.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Sem dados para resumir"));
    }

    @Test
    void deveSubstituirTextoComRecomendacaoPeloResumoDeterministico() throws Exception {
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", T0));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", quote("100", T0)));
        when(llm.ask(anyString())).thenReturn("Recomendo comprar agora, o preço vai subir.");

        mockMvc.perform(get("/api/v1/watchlist/{id}/summary", item.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardrail.status").value("FALLBACK"))
                .andExpect(jsonPath("$.guardrail.violations[*].rule").value(hasItem("RECOMENDACAO")))
                .andExpect(jsonPath("$.summary").value(containsString("BTCUSDT (criptomoeda)")))
                .andExpect(jsonPath("$.attribution").value(containsString("Fonte: binance")));
    }

    private static Quote quote(String price, Instant at) {
        return new Quote(
                "BTCUSDT",
                new BigDecimal(price),
                new BigDecimal("0.5"),
                new BigDecimal("110"),
                new BigDecimal("90"),
                new BigDecimal("1000"),
                "binance",
                at,
                at);
    }
}