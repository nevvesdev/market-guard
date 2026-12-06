package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.service.CryptoQuoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CryptoController.class)
class CryptoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CryptoQuoteService service;

    @Test
    void deveRetornarCotacaoComFonteEHorarios() throws Exception {
        when(service.getQuote("BTCUSDT")).thenReturn(new Quote(
                "BTCUSDT",
                new BigDecimal("100.5"),
                new BigDecimal("1.25"),
                new BigDecimal("110"),
                new BigDecimal("95"),
                new BigDecimal("1500.75"),
                "binance",
                Instant.parse("2026-12-05T19:59:00Z"),
                Instant.parse("2026-12-05T20:00:00Z")));

        mockMvc.perform(get("/api/v1/crypto/BTCUSDT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("BTCUSDT"))
                .andExpect(jsonPath("$.price").value(100.5))
                .andExpect(jsonPath("$.source").value("binance"))
                .andExpect(jsonPath("$.marketTime").value("2026-12-05T19:59:00Z"))
                .andExpect(jsonPath("$.fetchedAt").value("2026-12-05T20:00:00Z"));
    }

    @Test
    void devePassarOSimboloDaUrlParaOServico() throws Exception {
        when(service.getQuote("ETHUSDT")).thenReturn(new Quote(
                "ETHUSDT", BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE,
                "binance", Instant.parse("2026-12-05T19:59:00Z"), Instant.parse("2026-12-05T20:00:00Z")));

        mockMvc.perform(get("/api/v1/crypto/ETHUSDT")).andExpect(status().isOk());

        verify(service).getQuote("ETHUSDT");
    }

    @Test
    void deveRejeitarSimboloInvalidoComBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/crypto/AB")).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}