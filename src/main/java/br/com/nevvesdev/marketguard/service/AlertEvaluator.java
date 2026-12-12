package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.AlertRuleRepository;
import br.com.nevvesdev.marketguard.repository.QuoteSnapshotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class AlertEvaluator {

    private static final Logger log = LoggerFactory.getLogger(AlertEvaluator.class);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final AlertRuleRepository ruleRepository;
    private final AlertEventRepository eventRepository;
    private final QuoteSnapshotRepository snapshots;
    private final AlertNotifier notifier;

    public AlertEvaluator(AlertRuleRepository ruleRepository,
                          AlertEventRepository eventRepository,
                          QuoteSnapshotRepository snapshots,
                          AlertNotifier notifier) {
        this.ruleRepository = ruleRepository;
        this.eventRepository = eventRepository;
        this.snapshots = snapshots;
        this.notifier = notifier;
    }

    @EventListener
    public void onQuoteCollected(QuoteCollectedEvent event) {
        try {
            evaluate(event);
        } catch (RuntimeException ex) {
            log.error("Falha ao avaliar alertas de {} {}", event.assetType(), event.symbol(), ex);
        }
    }

    public List<AlertEvent> evaluate(QuoteCollectedEvent event) {
        List<AlertEvent> fired = new ArrayList<>();
        Instant now = event.fetchedAt();
        for (AlertRule rule : ruleRepository.findByWatchlistItemId(event.watchlistItemId())) {
            if (rule.inCooldown(now)) {
                continue;
            }
            Instant cutoff = now.minus(Duration.ofMinutes(rule.getWindowMinutes()));
            Optional<QuoteSnapshot> reference = snapshots
                    .findFirstByAssetTypeAndSymbolAndFetchedAtLessThanEqualOrderByFetchedAtDesc(
                            event.assetType(), event.symbol(), cutoff);
            if (reference.isEmpty() || reference.get().getPrice().signum() <= 0) {
                continue;
            }
            BigDecimal referencePrice = reference.get().getPrice();
            BigDecimal change = event.price()
                    .subtract(referencePrice)
                    .multiply(HUNDRED)
                    .divide(referencePrice, 4, RoundingMode.HALF_UP);
            if (!rule.getDirection().matches(change, rule.getThresholdPercent())) {
                continue;
            }
            AlertEvent alert = eventRepository.save(AlertEvent.of(rule, event, referencePrice, change));
            rule.markTriggered(now);
            ruleRepository.save(rule);
            notifier.send(alert);
            fired.add(alert);
        }
        return fired;
    }
}