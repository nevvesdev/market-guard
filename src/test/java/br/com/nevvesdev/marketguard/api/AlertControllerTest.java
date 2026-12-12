package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.service.AlertRuleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AlertController.class)
class AlertControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertRuleService service;

    @Test
    void deveListarAlertasRecentesComLimitePadrao() throws Exception {
        AlertRule rule = new AlertRule(1L, AlertDirection.DROP, new BigDecimal("3"), 60, 30, NOW);
        ReflectionTestUtils.setField(rule, "id", 4L);
        AlertEvent event = AlertEvent.of(
                rule,
                new QuoteCollectedEvent(1L, AssetType.CRYPTO, "BTCUSDT", new BigDecimal("96"), NOW),
                new BigDecimal("100"),
                new BigDecimal("-4"));
        when(service.recentEvents(20)).thenReturn(List.of(event));

        mockMvc.perform(get("/api/v1/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].symbol").value("BTCUSDT"))
                .andExpect(jsonPath("$[0].direction").value("DROP"))
                .andExpect(jsonPath("$[0].alertRuleId").value(4))
                .andExpect(jsonPath("$[0].changePercent").value(-4))
                .andExpect(jsonPath("$[0].triggeredAt").value("2026-12-05T20:00:00Z"));
    }

    @Test
    void deveRejeitarLimiteZeroComBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/alerts?limit=0")).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}