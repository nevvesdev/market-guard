package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.client.LlmGatewayClient;
import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.NoMarketDataException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.guardrail.GuardrailChain;
import br.com.nevvesdev.marketguard.model.GuardrailReport;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.MarketSummary;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.model.SummaryStatus;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class MarketSummaryService {

    static final int SNAPSHOT_WINDOW = 48;
    static final int ALERT_LIMIT = 5;

    private static final Logger log = LoggerFactory.getLogger(MarketSummaryService.class);

    private final WatchlistRepository watchlist;
    private final QuoteSnapshotRepository snapshots;
    private final AlertEventRepository events;
    private final LlmGatewayClient llm;
    private final GuardrailChain guardrails;
    private final SummaryMetrics metrics;
    private final Clock clock;

    public MarketSummaryService(WatchlistRepository watchlist,
                                QuoteSnapshotRepository snapshots,
                                AlertEventRepository events,
                                LlmGatewayClient llm,
                                GuardrailChain guardrails,
                                SummaryMetrics metrics,
                                Clock clock) {
        this.watchlist = watchlist;
        this.snapshots = snapshots;
        this.events = events;
        this.llm = llm;
        this.guardrails = guardrails;
        this.metrics = metrics;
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
        String generated = metrics.timeLlmCall(() -> llm.ask(SummaryPromptBuilder.build(facts)));

        List<GuardrailViolation> violations = guardrails.check(generated, facts);
        String text = generated;
        GuardrailReport report = new GuardrailReport(SummaryStatus.VERIFIED, List.of());
        if (!violations.isEmpty()) {
            log.warn("Resumo do item {} bloqueado pelos guardrails: {}", id, violations);
            violations.forEach(violation -> metrics.recordViolation(violation.rule()));
            text = FallbackSummaryBuilder.build(facts);
            report = new GuardrailReport(SummaryStatus.FALLBACK, violations);
        }
        metrics.recordSummary(report.status());
        return new MarketSummary(text, AttributionBuilder.build(facts), report, facts, Instant.now(clock));
    }
}