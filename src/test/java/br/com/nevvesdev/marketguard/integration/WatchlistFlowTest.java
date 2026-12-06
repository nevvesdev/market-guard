package br.com.nevvesdev.marketguard.integration;

import br.com.nevvesdev.marketguard.client.BinanceClient;
import br.com.nevvesdev.marketguard.client.BinanceTicker;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import br.com.nevvesdev.marketguard.scheduler.CollectionResult;
import br.com.nevvesdev.marketguard.scheduler.QuoteCollector;
import br.com.nevvesdev.marketguard.support.PostgresTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "market.collector.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class WatchlistFlowTest {

    private static final String BODY = "{\"assetType\":\"CRYPTO\",\"symbol\":\"btcusdt\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WatchlistRepository watchlist;

    @Autowired
    private QuoteSnapshotRepository snapshots;

    @Autowired
    private QuoteCollector collector;

    @MockitoBean
    private BinanceClient binanceClient;

    @BeforeEach
    void clean() {
        snapshots.deleteAll();
        watchlist.deleteAll();
    }

    @Test
    void deveAdicionarConsultarHistoricoERemoverUmAtivo() throws Exception {
        when(binanceClient.fetchTicker24h("BTCUSDT")).thenReturn(ticker());

        mockMvc.perform(post("/api/v1/watchlist").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.symbol").value("BTCUSDT"))
                .andExpect(jsonPath("$.assetType").value("CRYPTO"));

        mockMvc.perform(get("/api/v1/watchlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        Long id = watchlist.findAll().get(0).getId();

        mockMvc.perform(get("/api/v1/watchlist/{id}/snapshots", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].source").value("binance"))
                .andExpect(jsonPath("$[0].price").value(67000.5));

        mockMvc.perform(delete("/api/v1/watchlist/{id}", id)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/watchlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deveRecusarAtivoDuplicadoSemConsultarOProvedorDeNovo() throws Exception {
        when(binanceClient.fetchTicker24h("BTCUSDT")).thenReturn(ticker());

        mockMvc.perform(post("/api/v1/watchlist").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/watchlist").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());

        verify(binanceClient, times(1)).fetchTicker24h("BTCUSDT");
        assertThat(watchlist.count()).isEqualTo(1);
    }

    @Test
    void naoDevePersistirAtivoQueOProvedorNaoConhece() throws Exception {
        when(binanceClient.fetchTicker24h("ZZZZZZ")).thenThrow(new SymbolNotFoundException("binance", "ZZZZZZ"));

        mockMvc.perform(post("/api/v1/watchlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetType\":\"CRYPTO\",\"symbol\":\"ZZZZZZ\"}"))
                .andExpect(status().isNotFound());

        assertThat(watchlist.count()).isZero();
        assertThat(snapshots.count()).isZero();
    }

    @Test
    void deveColetarEGravarSnapshotParaItensDaWatchlist() {
        watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", Instant.parse("2026-12-05T10:00:00Z")));
        when(binanceClient.fetchTicker24h("BTCUSDT")).thenReturn(ticker());

        CollectionResult result = collector.collectOnce();

        assertThat(result.collected()).isEqualTo(1);
        assertThat(result.failed()).isZero();
        assertThat(snapshots.count()).isEqualTo(1);
    }

    private static BinanceTicker ticker() {
        return new BinanceTicker("BTCUSDT", "67000.50", "-0.371", "67800", "66500", "15000.12", 1796586400000L);
    }
}