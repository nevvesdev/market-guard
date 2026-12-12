package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.model.AlertDirection;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertRuleResponse(
        Long id,
        Long watchlistItemId,
        AlertDirection direction,
        BigDecimal thresholdPercent,
        int windowMinutes,
        int cooldownMinutes,
        Instant createdAt,
        Instant lastTriggeredAt) {

    public static AlertRuleResponse from(AlertRule rule) {
        return new AlertRuleResponse(
                rule.getId(),
                rule.getWatchlistItemId(),
                rule.getDirection(),
                rule.getThresholdPercent(),
                rule.getWindowMinutes(),
                rule.getCooldownMinutes(),
                rule.getCreatedAt(),
                rule.getLastTriggeredAt());
    }
}