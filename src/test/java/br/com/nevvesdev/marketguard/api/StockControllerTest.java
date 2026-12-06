package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.service.StockQuoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StockController.class)
class StockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StockQuoteService service;

    @Test
    void deveRetornarCotacaoDaAcaoComFonte() throws Exception {
        when(service.getQuote("PETR4")).thenReturn(new Quote(
                "PETR4",
                new BigDecimal("38.5"),
                new BigDecimal("0.78"),
                new BigDecimal("39"),
                new BigDecimal("38.2"),
                new BigDecimal("42858200"),
                "brapi",
                Instant.parse("2026-12-05T20:07:36Z"),
                Instant.parse("2026-12-05T20:10:00Z")));

        mockMvc.perform(get("/api/v1/stocks/PETR4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("PETR4"))
                .andExpect(jsonPath("$.price").value(38.5))
                .andExpect(jsonPath("$.source").value("brapi"))
                .andExpect(jsonPath("$.marketTime").value("2026-12-05T20:07:36Z"));
    }

    @Test
    void deveRejeitarTickerInvalidoComBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/stocks/12345")).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}