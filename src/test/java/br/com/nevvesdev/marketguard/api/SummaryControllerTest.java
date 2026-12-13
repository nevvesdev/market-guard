package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.exception.LlmRateLimitException;
import br.com.nevvesdev.marketguard.exception.LlmTimeoutException;
import br.com.nevvesdev.marketguard.exception.LlmUnavailableException;
import br.com.nevvesdev.marketguard.exception.NoMarketDataException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.MarketSummary;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.service.MarketSummaryService;
import br.com.nevvesdev.marketguard.model.GuardrailReport;
import br.com.nevvesdev.marketguard.model.SummaryStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SummaryController.class)
class SummaryControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MarketSummaryService service;

    @Test
    void deveRetornarOResumoComOsFatosUsados() throws Exception {
        SummaryFacts facts = new SummaryFacts(
                "BTCUSDT", AssetType.CRYPTO, new BigDecimal("100.5"), new BigDecimal("0.5"),
                new BigDecimal("110"), new BigDecimal("90"), "binance", NOW, NOW, 3, NOW,
                new BigDecimal("1.5"), List.of());
        MarketSummary summary = new MarketSummary(
                "Resumo de teste.",
                "Fonte: binance.",
                new GuardrailReport(SummaryStatus.VERIFIED, List.of()),
                facts,
                NOW);
        when(service.summarize(1L)).thenReturn(summary);

        mockMvc.perform(get("/api/v1/watchlist/1/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Resumo de teste."))
                .andExpect(jsonPath("$.attribution").value("Fonte: binance."))
                .andExpect(jsonPath("$.guardrail.status").value("VERIFIED"))
                .andExpect(jsonPath("$.guardrail.violations.length()").value(0))
                .andExpect(jsonPath("$.facts.symbol").value("BTCUSDT"))
                .andExpect(jsonPath("$.facts.assetType").value("CRYPTO"))
                .andExpect(jsonPath("$.facts.source").value("binance"))
                .andExpect(jsonPath("$.facts.snapshotCount").value(3))
                .andExpect(jsonPath("$.generatedAt").value("2026-12-05T20:00:00Z"));
    }

    @Test
    void deveResponder404QuandoOItemNaoExiste() throws Exception {
        when(service.summarize(9L)).thenThrow(new WatchlistItemNotFoundException(9L));

        mockMvc.perform(get("/api/v1/watchlist/9/summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Item não encontrado na watchlist"));
    }

    @Test
    void deveResponder409QuandoAindaNaoHaCotacoes() throws Exception {
        when(service.summarize(1L)).thenThrow(new NoMarketDataException(1L));

        mockMvc.perform(get("/api/v1/watchlist/1/summary"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Sem dados para resumir"));
    }

    @Test
    void deveResponder429ComRetryAfterQuandoOGatewayLimita() throws Exception {
        when(service.summarize(1L)).thenThrow(new LlmRateLimitException(Duration.ofSeconds(30)));

        mockMvc.perform(get("/api/v1/watchlist/1/summary"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "30"))
                .andExpect(jsonPath("$.title").value("Limite do gateway de LLM excedido"));
    }

    @Test
    void deveResponder504QuandoOGatewayNaoRespondeATempo() throws Exception {
        when(service.summarize(1L)).thenThrow(new LlmTimeoutException(new RuntimeException("timeout")));

        mockMvc.perform(get("/api/v1/watchlist/1/summary"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.title").value("Gateway de LLM não respondeu a tempo"));
    }

    @Test
    void deveResponder502QuandoOGatewayFalha() throws Exception {
        when(service.summarize(1L)).thenThrow(new LlmUnavailableException("fora do ar"));

        mockMvc.perform(get("/api/v1/watchlist/1/summary"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Gateway de LLM indisponível"));
    }
}