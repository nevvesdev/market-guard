package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.service.StockQuoteService;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stocks")
public class StockController {

    private final StockQuoteService service;

    public StockController(StockQuoteService service) {
        this.service = service;
    }

    @GetMapping("/{ticker}")
    public Quote quote(@PathVariable
                       @Pattern(regexp = "^[A-Za-z]{4}[0-9]{1,2}[A-Za-z]?$", message = "ticker inválido") String ticker) {
        return service.getQuote(ticker);
    }
}