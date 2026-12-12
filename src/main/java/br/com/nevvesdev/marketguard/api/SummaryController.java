package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.model.MarketSummary;
import br.com.nevvesdev.marketguard.service.MarketSummaryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/watchlist")
public class SummaryController {

    private final MarketSummaryService service;

    public SummaryController(MarketSummaryService service) {
        this.service = service;
    }

    @GetMapping("/{id}/summary")
    public MarketSummary summary(@PathVariable Long id) {
        return service.summarize(id);
    }
}