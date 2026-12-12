package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.exception.AlertRuleNotFoundException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.AlertRuleRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class AlertRuleService {

    private final AlertRuleRepository rules;
    private final AlertEventRepository events;
    private final WatchlistRepository watchlist;
    private final Clock clock;

    public AlertRuleService(AlertRuleRepository rules,
                            AlertEventRepository events,
                            WatchlistRepository watchlist,
                            Clock clock) {
        this.rules = rules;
        this.events = events;
        this.watchlist = watchlist;
        this.clock = clock;
    }

    public AlertRule create(Long watchlistItemId,
                            AlertDirection direction,
                            BigDecimal thresholdPercent,
                            int windowMinutes,
                            int cooldownMinutes) {
        if (!watchlist.existsById(watchlistItemId)) {
            throw new WatchlistItemNotFoundException(watchlistItemId);
        }
        return rules.save(new AlertRule(
                watchlistItemId, direction, thresholdPercent, windowMinutes, cooldownMinutes, Instant.now(clock)));
    }

    public List<AlertRule> list() {
        return rules.findAllByOrderByIdAsc();
    }

    public void remove(Long id) {
        if (!rules.existsById(id)) {
            throw new AlertRuleNotFoundException(id);
        }
        rules.deleteById(id);
    }

    public List<AlertEvent> recentEvents(int limit) {
        return events.findAllByOrderByTriggeredAtDesc(Limit.of(limit));
    }
}