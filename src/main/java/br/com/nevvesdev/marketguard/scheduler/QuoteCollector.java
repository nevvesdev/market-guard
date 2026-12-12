package br.com.nevvesdev.marketguard.scheduler;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.MarketDataException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import br.com.nevvesdev.marketguard.service.MarketSchedule;
import br.com.nevvesdev.marketguard.service.QuoteLookupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class QuoteCollector {

    private static final Logger log = LoggerFactory.getLogger(QuoteCollector.class);

    private final WatchlistRepository watchlist;
    private final QuoteSnapshotRepository snapshots;
    private final QuoteLookupService lookup;
    private final MarketSchedule schedule;
    private final ApplicationEventPublisher publisher;

    public QuoteCollector(WatchlistRepository watchlist,
                          QuoteSnapshotRepository snapshots,
                          QuoteLookupService lookup,
                          MarketSchedule schedule,
                          ApplicationEventPublisher publisher) {
        this.watchlist = watchlist;
        this.snapshots = snapshots;
        this.lookup = lookup;
        this.schedule = schedule;
        this.publisher = publisher;
    }

    @Scheduled(
            fixedDelayString = "${market.collector.interval:PT5M}",
            initialDelayString = "${market.collector.initial-delay:PT10S}")
    public void run() {
        CollectionResult result = collectOnce();
        log.info("Coleta concluída: {} coletados, {} falhas, {} ignorados",
                result.collected(), result.failed(), result.skipped());
    }

    public CollectionResult collectOnce() {
        boolean stocksOpen = schedule.isStockMarketOpen();
        int collected = 0;
        int failed = 0;
        int skipped = 0;
        for (WatchlistItem item : watchlist.findAllByOrderByCreatedAtAsc()) {
            if (item.getAssetType() == AssetType.STOCK && !stocksOpen) {
                skipped++;
                continue;
            }
            try {
                Quote quote = lookup.lookup(item.getAssetType(), item.getSymbol());
                snapshots.save(QuoteSnapshot.of(item.getAssetType(), item.getSymbol(), quote));
                collected++;
                publisher.publishEvent(new QuoteCollectedEvent(
                        item.getId(), item.getAssetType(), item.getSymbol(), quote.price(), quote.fetchedAt()));
            } catch (MarketDataException ex) {
                failed++;
                log.warn("Falha ao coletar {} {} no provedor {}: {}",
                        item.getAssetType(), item.getSymbol(), ex.source(), ex.getMessage());
            } catch (RuntimeException ex) {
                failed++;
                log.error("Erro inesperado ao coletar {} {}", item.getAssetType(), item.getSymbol(), ex);
            }
        }
        return new CollectionResult(collected, failed, skipped);
    }
}