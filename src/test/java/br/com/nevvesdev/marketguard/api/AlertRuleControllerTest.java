package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.exception.AlertRuleNotFoundException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.service.AlertRuleService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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

@WebMvcTest(AlertRuleController.class)
class AlertRuleControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    private static final String VALID_BODY = """
            {
              "watchlistItemId": 1,
              "direction": "DROP",
              "thresholdPercent": 3.5,
              "windowMinutes": 60,
              "cooldownMinutes": 30
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertRuleService service;

    @Test
    void deveCriarRegraERetornarLocation() throws Exception {
        when(service.create(any(), any(), any(), anyInt(), anyInt())).thenReturn(rule(1L));

        mockMvc.perform(post("/api/v1/alert-rules").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/alert-rules/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.direction").value("DROP"))
                .andExpect(jsonPath("$.thresholdPercent").value(3.5))
                .andExpect(jsonPath("$.windowMinutes").value(60));
    }

    @Test
    void deveRejeitarLimiteZeroComBadRequest() throws Exception {
        String body = VALID_BODY.replace("3.5", "0");

        mockMvc.perform(post("/api/v1/alert-rules").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void deveRejeitarRegraSemJanelaComBadRequest() throws Exception {
        String body = """
                {"watchlistItemId":1,"direction":"DROP","thresholdPercent":3,"cooldownMinutes":30}
                """;

        mockMvc.perform(post("/api/v1/alert-rules").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void deveResponder404QuandoOItemDaWatchlistNaoExiste() throws Exception {
        when(service.create(any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new WatchlistItemNotFoundException(1L));

        mockMvc.perform(post("/api/v1/alert-rules").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Item não encontrado na watchlist"));
    }

    @Test
    void deveListarRegras() throws Exception {
        when(service.list()).thenReturn(List.of(rule(1L)));

        mockMvc.perform(get("/api/v1/alert-rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].watchlistItemId").value(1))
                .andExpect(jsonPath("$[0].cooldownMinutes").value(30));
    }

    @Test
    void deveRemoverRegraComNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/alert-rules/1")).andExpect(status().isNoContent());

        verify(service).remove(1L);
    }

    @Test
    void deveResponder404AoRemoverRegraInexistente() throws Exception {
        doThrow(new AlertRuleNotFoundException(9L)).when(service).remove(9L);

        mockMvc.perform(delete("/api/v1/alert-rules/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Regra de alerta não encontrada"));
    }

    private static AlertRule rule(long id) {
        AlertRule rule = new AlertRule(1L, AlertDirection.DROP, new BigDecimal("3.5"), 60, 30, NOW);
        ReflectionTestUtils.setField(rule, "id", id);
        return rule;
    }
}