package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.DuplicateWatchlistItemException;
import br.com.nevvesdev.marketguard.exception.InvalidSymbolException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.service.WatchlistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WatchlistController.class)
class WatchlistControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WatchlistService service;

    @Test
    void deveCriarItemERetornarLocation() throws Exception {
        when(service.add(AssetType.CRYPTO, "BTCUSDT")).thenReturn(item(1L, AssetType.CRYPTO, "BTCUSDT"));

        mockMvc.perform(post("/api/v1/watchlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetType\":\"CRYPTO\",\"symbol\":\"BTCUSDT\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/watchlist/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.assetType").value("CRYPTO"))
                .andExpect(jsonPath("$.symbol").value("BTCUSDT"));
    }

    @Test
    void deveRejeitarSimboloEmBrancoComBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/watchlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetType\":\"CRYPTO\",\"symbol\":\"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void deveRejeitarTipoDeAtivoDesconhecidoComBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/watchlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetType\":\"FOREX\",\"symbol\":\"EURUSD\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void deveResponder400QuandoOFormatoDoSimboloNaoCombinaComOTipo() throws Exception {
        when(service.add(AssetType.STOCK, "12345"))
                .thenThrow(new InvalidSymbolException(AssetType.STOCK, "12345"));

        mockMvc.perform(post("/api/v1/watchlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetType\":\"STOCK\",\"symbol\":\"12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Símbolo inválido"));
    }

    @Test
    void deveResponder409QuandoOAtivoJaEstaNaWatchlist() throws Exception {
        when(service.add(AssetType.CRYPTO, "BTCUSDT"))
                .thenThrow(new DuplicateWatchlistItemException(AssetType.CRYPTO, "BTCUSDT"));

        mockMvc.perform(post("/api/v1/watchlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetType\":\"CRYPTO\",\"symbol\":\"BTCUSDT\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Ativo já monitorado"));
    }

    @Test
    void deveRemoverItemComNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/watchlist/1")).andExpect(status().isNoContent());

        verify(service).remove(1L);
    }

    @Test
    void deveResponder404AoRemoverItemInexistente() throws Exception {
        doThrow(new WatchlistItemNotFoundException(99L)).when(service).remove(99L);

        mockMvc.perform(delete("/api/v1/watchlist/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Item não encontrado na watchlist"));
    }

    @Test
    void deveListarItens() throws Exception {
        when(service.list()).thenReturn(List.of(item(1L, AssetType.STOCK, "PETR4")));

        mockMvc.perform(get("/api/v1/watchlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].symbol").value("PETR4"))
                .andExpect(jsonPath("$[0].assetType").value("STOCK"));
    }

    @Test
    void deveListarSnapshotsComLimitePadrao() throws Exception {
        QuoteSnapshot snapshot = QuoteSnapshot.of(AssetType.CRYPTO, "BTCUSDT", new Quote(
                "BTCUSDT", new BigDecimal("100.5"), BigDecimal.ONE, new BigDecimal("110"),
                new BigDecimal("90"), new BigDecimal("1000"), "binance", NOW, NOW));
        when(service.history(1L, 20)).thenReturn(List.of(snapshot));

        mockMvc.perform(get("/api/v1/watchlist/1/snapshots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].source").value("binance"))
                .andExpect(jsonPath("$[0].price").value(100.5))
                .andExpect(jsonPath("$[0].fetchedAt").value("2026-12-05T20:00:00Z"));
    }

    @Test
    void deveRejeitarLimiteZeroComBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/watchlist/1/snapshots?limit=0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    private static WatchlistItem item(long id, AssetType assetType, String symbol) {
        WatchlistItem item = new WatchlistItem(assetType, symbol, NOW);
        ReflectionTestUtils.setField(item, "id", id);
        return item;
    }
}