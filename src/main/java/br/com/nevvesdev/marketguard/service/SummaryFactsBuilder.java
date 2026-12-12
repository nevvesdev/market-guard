package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.model.SummaryFacts.AlertFact;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class SummaryFactsBuilder {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private SummaryFactsBuilder() {
    }

    public static SummaryFacts build(WatchlistItem item, List<QuoteSnapshot> latestFirst, List<AlertEvent> alerts) {
        QuoteSnapshot latest = latestFirst.get(0);
        QuoteSnapshot oldest = latestFirst.get(latestFirst.size() - 1);
        BigDecimal observedChange = null;
        if (latestFirst.size() > 1 && oldest.getPrice().signum() > 0) {
            observedChange = latest.getPrice()
                    .subtract(oldest.getPrice())
                    .multiply(HUNDRED)
                    .divide(oldest.getPrice(), 4, RoundingMode.HALF_UP);
        }
        List<AlertFact> alertFacts = alerts.stream()
                .map(alert -> new AlertFact(
                        alert.getDirection(),
                        alert.getWindowMinutes(),
                        alert.getChangePercent(),
                        alert.getTriggeredAt()))
                .toList();
        return new SummaryFacts(
                item.getSymbol(),
                item.getAssetType(),
                latest.getPrice(),
                latest.getChangePercent(),
                latest.getHigh(),
                latest.getLow(),
                latest.getSource(),
                latest.getMarketTime(),
                latest.getFetchedAt(),
                latestFirst.size(),
                oldest.getFetchedAt(),
                observedChange,
                alertFacts);
    }
}