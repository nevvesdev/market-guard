package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.exception.MarketDataRateLimitException;
import br.com.nevvesdev.marketguard.exception.MarketDataTimeoutException;
import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import br.com.nevvesdev.marketguard.service.CryptoQuoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CryptoController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CryptoQuoteService service;

    @Test
    void deveResponder404QuandoAtivoNaoExiste() throws Exception {
        when(service.getQuote("BTCUSDT")).thenThrow(new SymbolNotFoundException("binance", "BTCUSDT"));

        mockMvc.perform(get("/api/v1/crypto/BTCUSDT"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ativo não encontrado"))
                .andExpect(jsonPath("$.source").value("binance"));
    }

    @Test
    void deveResponder429ComRetryAfterQuandoProvedorLimita() throws Exception {
        when(service.getQuote("BTCUSDT"))
                .thenThrow(new MarketDataRateLimitException("binance", Duration.ofSeconds(30)));

        mockMvc.perform(get("/api/v1/crypto/BTCUSDT"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "30"))
                .andExpect(jsonPath("$.title").value("Limite do provedor de dados excedido"));
    }

    @Test
    void deveResponder504QuandoProvedorNaoRespondeANTempo() throws Exception {
        when(service.getQuote("BTCUSDT"))
                .thenThrow(new MarketDataTimeoutException("binance", new RuntimeException("timeout")));

        mockMvc.perform(get("/api/v1/crypto/BTCUSDT"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.title").value("Provedor de dados não respondeu a tempo"));
    }

    @Test
    void deveResponder502QuandoProvedorFalha() throws Exception {
        when(service.getQuote("BTCUSDT"))
                .thenThrow(new MarketDataUnavailableException("binance", "falha"));

        mockMvc.perform(get("/api/v1/crypto/BTCUSDT"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Provedor de dados indisponível"))
                .andExpect(jsonPath("$.source").value("binance"));
    }

    @Test
    void deveResponder500SemVazarDetalhesParaErrosInesperados() throws Exception {
        when(service.getQuote("BTCUSDT")).thenThrow(new IllegalStateException("segredo interno"));

        mockMvc.perform(get("/api/v1/crypto/BTCUSDT"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Erro interno"))
                .andExpect(jsonPath("$.detail").value("Ocorreu um erro inesperado"));
    }
}