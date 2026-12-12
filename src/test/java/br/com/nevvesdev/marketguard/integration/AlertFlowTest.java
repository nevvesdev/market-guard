package br.com.nevvesdev.marketguard.integration;

import br.com.nevvesdev.marketguard.client.BinanceClient;
import br.com.nevvesdev.marketguard.client.BinanceTicker;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "market.collector.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class AlertFlowTest {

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
    void deveDispararAlertaDeQuedaEBloquearRepeticaoDuranteOCooldown() throws Exception {
        Long itemId = seedItemWithHistory("100");
        createDropRule(itemId);
        when(binanceClient.fetchTicker24h("BTCUSDT")).thenReturn(ticker("95"));

        CollectionResult first = collector.collectOnce();
        CollectionResult second = collector.collectOnce();

        assertThat(first.collected()).isEqualTo(1);
        assertThat(second.collected()).isEqualTo(1);
        mockMvc.perform(get("/api/v1/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].symbol").value("BTCUSDT"))
                .andExpect(jsonPath("$[0].direction").value("DROP"))
                .andExpect(jsonPath("$[0].changePercent").value(-5.0))
                .andExpect(jsonPath("$[0].referencePrice").value(100.0))
                .andExpect(jsonPath("$[0].currentPrice").value(95.0));
    }

    @Test
    void naoDeveDispararAlertaQuandoOPrecoNaoCaiu() throws Exception {
        Long itemId = seedItemWithHistory("100");
        createDropRule(itemId);
        when(binanceClient.fetchTicker24h("BTCUSDT")).thenReturn(ticker("101"));

        collector.collectOnce();

        mockMvc.perform(get("/api/v1/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deveResponder404AoCriarRegraParaItemInexistente() throws Exception {
        mockMvc.perform(post("/api/v1/alert-rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"watchlistItemId\":999999,\"direction\":\"DROP\",\"thresholdPercent\":3,"
                                + "\"windowMinutes\":60,\"cooldownMinutes\":30}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Item não encontrado na watchlist"));
    }

    private Long seedItemWithHistory(String oldPrice) {
        Instant twoHoursAgo = Instant.now().minus(Duration.ofHours(2));
        WatchlistItem item = watchlist.save(new WatchlistItem(AssetType.CRYPTO, "BTCUSDT", twoHoursAgo));
        snapshots.save(QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", new Quote(
                "BTCUSDT",
                new BigDecimal(oldPrice),
                BigDecimal.ZERO,
                new BigDecimal(oldPrice),
                new BigDecimal(oldPrice),
                BigDecimal.ONE,
                "binance",
                twoHoursAgo,
                twoHoursAgo)));
        return item.getId();
    }

    private void createDropRule(Long itemId) throws Exception {
        String body = "{\"watchlistItemId\":%d,\"direction\":\"DROP\",\"thresholdPercent\":3,\"windowMinutes\":60,\"cooldownMinutes\":30}"
                .formatted(itemId);
        mockMvc.perform(post("/api/v1/alert-rules").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    private static BinanceTicker ticker(String price) {
        return new BinanceTicker("BTCUSDT", price, "0", price, price, "1000", 1796586400000L);
    }
}