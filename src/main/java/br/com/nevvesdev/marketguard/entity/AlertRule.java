package br.com.nevvesdev.marketguard.entity;

import br.com.nevvesdev.marketguard.model.AlertDirection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "alert_rule")
public class AlertRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "watchlist_item_id", nullable = false)
    private Long watchlistItemId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AlertDirection direction;

    @Column(name = "threshold_percent", nullable = false, precision = 10, scale = 4)
    private BigDecimal thresholdPercent;

    @Column(name = "window_minutes", nullable = false)
    private int windowMinutes;

    @Column(name = "cooldown_minutes", nullable = false)
    private int cooldownMinutes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_triggered_at")
    private Instant lastTriggeredAt;

    protected AlertRule() {
    }

    public AlertRule(Long watchlistItemId,
                     AlertDirection direction,
                     BigDecimal thresholdPercent,
                     int windowMinutes,
                     int cooldownMinutes,
                     Instant createdAt) {
        this.watchlistItemId = watchlistItemId;
        this.direction = direction;
        this.thresholdPercent = thresholdPercent;
        this.windowMinutes = windowMinutes;
        this.cooldownMinutes = cooldownMinutes;
        this.createdAt = createdAt;
    }

    public boolean inCooldown(Instant now) {
        return lastTriggeredAt != null
                && now.isBefore(lastTriggeredAt.plus(Duration.ofMinutes(cooldownMinutes)));
    }

    public void markTriggered(Instant now) {
        this.lastTriggeredAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getWatchlistItemId() {
        return watchlistItemId;
    }

    public AlertDirection getDirection() {
        return direction;
    }

    public BigDecimal getThresholdPercent() {
        return thresholdPercent;
    }

    public int getWindowMinutes() {
        return windowMinutes;
    }

    public int getCooldownMinutes() {
        return cooldownMinutes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastTriggeredAt() {
        return lastTriggeredAt;
    }
}