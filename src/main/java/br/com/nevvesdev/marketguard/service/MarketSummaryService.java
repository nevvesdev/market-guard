package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.client.LlmGatewayClient;
import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.NoMarketDataException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.MarketSummary;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class MarketSummaryService {

    static final int SNAPSHOT_WINDOW = 48;
    static final int ALERT_LIMIT = 5;

    private final WatchlistRepository watchlist;
    private final QuoteSnapshotRepository snapshots;
    private final AlertEventRepository events;
    private final LlmGatewayClient llm;
    private final Clock clock;

    public MarketSummaryService(WatchlistRepository watchlist,
                                QuoteSnapshotRepository snapshots,
                                AlertEventRepository events,
                                LlmGatewayClient llm,
                                Clock clock) {
        this.watchlist = watchlist;
        this.snapshots = snapshots;
        this.events = events;
        this.llm = llm;
        this.clock = clock;
    }

    public MarketSummary summarize(Long id) {
        WatchlistItem item = watchlist.findById(id)
                .orElseThrow(() -> new WatchlistItemNotFoundException(id));
        List<QuoteSnapshot> history = snapshots.findByAssetTypeAndSymbolOrderByFetchedAtDesc(
                item.getAssetType(), item.getSymbol(), Limit.of(SNAPSHOT_WINDOW));
        if (history.isEmpty()) {
            throw new NoMarketDataException(id);
        }
        List<AlertEvent> alerts = events.findByAssetTypeAndSymbolOrderByTriggeredAtDesc(
                item.getAssetType(), item.getSymbol(), Limit.of(ALERT_LIMIT));
        SummaryFacts facts = SummaryFactsBuilder.build(item, history, alerts);
        String text = llm.ask(SummaryPromptBuilder.build(facts));
        return new MarketSummary(text, facts, Instant.now(clock));
    }
}