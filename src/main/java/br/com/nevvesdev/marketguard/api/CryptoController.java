package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.service.CryptoQuoteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/crypto")
public class CryptoController {

    private final CryptoQuoteService service;

    public CryptoController(CryptoQuoteService service) {
        this.service = service;
    }

    @GetMapping("/{symbol}")
    public Quote quote(@PathVariable String symbol) {
        return service.getQuote(symbol);
    }
}