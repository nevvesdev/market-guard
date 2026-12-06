package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.exception.DuplicateWatchlistItemException;
import br.com.nevvesdev.marketguard.exception.InvalidSymbolException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class WatchlistService {

    private final WatchlistRepository watchlist;
    private final QuoteSnapshotRepository snapshots;
    private final QuoteLookupService lookup;
    private final Clock clock;

    public WatchlistService(WatchlistRepository watchlist,
                            QuoteSnapshotRepository snapshots,
                            QuoteLookupService lookup,
                            Clock clock) {
        this.watchlist = watchlist;
        this.snapshots = snapshots;
        this.lookup = lookup;
        this.clock = clock;
    }

    public List<WatchlistItem> list() {
        return watchlist.findAllByOrderByCreatedAtAsc();
    }

    public WatchlistItem add(AssetType assetType, String rawSymbol) {
        String symbol = rawSymbol.strip().toUpperCase(Locale.ROOT);
        if (!assetType.accepts(symbol)) {
            throw new InvalidSymbolException(assetType, symbol);
        }
        if (watchlist.existsByAssetTypeAndSymbol(assetType, symbol)) {
            throw new DuplicateWatchlistItemException(assetType, symbol);
        }
        Quote quote = lookup.lookup(assetType, symbol);
        WatchlistItem item;
        try {
            item = watchlist.save(new WatchlistItem(assetType, symbol, Instant.now(clock)));
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateWatchlistItemException(assetType, symbol);
        }
        snapshots.save(QuoteSnapshot.of(assetType, symbol, quote));
        return item;
    }

    public void remove(Long id) {
        if (!watchlist.existsById(id)) {
            throw new WatchlistItemNotFoundException(id);
        }
        watchlist.deleteById(id);
    }

    public List<QuoteSnapshot> history(Long id, int limit) {
        WatchlistItem item = watchlist.findById(id)
                .orElseThrow(() -> new WatchlistItemNotFoundException(id));
        return snapshots.findByAssetTypeAndSymbolOrderByFetchedAtDesc(
                item.getAssetType(), item.getSymbol(), Limit.of(limit));
    }
}