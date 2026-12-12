package br.com.nevvesdev.marketguard.entity;

import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.QuoteCollectedEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "alert_event")
public class AlertEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "alert_rule_id", nullable = false)
    private Long alertRuleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_type", nullable = false, length = 10)
    private AssetType assetType;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AlertDirection direction;

    @Column(name = "window_minutes", nullable = false)
    private int windowMinutes;

    @Column(name = "change_percent", nullable = false, precision = 24, scale = 4)
    private BigDecimal changePercent;

    @Column(name = "reference_price", nullable = false, precision = 24, scale = 8)
    private BigDecimal referencePrice;

    @Column(name = "current_price", nullable = false, precision = 24, scale = 8)
    private BigDecimal currentPrice;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt;

    protected AlertEvent() {
    }

    private AlertEvent(AlertRule rule, QuoteCollectedEvent event, BigDecimal referencePrice, BigDecimal changePercent) {
        this.alertRuleId = rule.getId();
        this.assetType = event.assetType();
        this.symbol = event.symbol();
        this.direction = rule.getDirection();
        this.windowMinutes = rule.getWindowMinutes();
        this.changePercent = changePercent;
        this.referencePrice = referencePrice;
        this.currentPrice = event.price();
        this.triggeredAt = event.fetchedAt();
    }

    public static AlertEvent of(AlertRule rule,
                                QuoteCollectedEvent event,
                                BigDecimal referencePrice,
                                BigDecimal changePercent) {
        return new AlertEvent(rule, event, referencePrice, changePercent);
    }

    public Long getId() {
        return id;
    }

    public Long getAlertRuleId() {
        return alertRuleId;
    }

    public AssetType getAssetType() {
        return assetType;
    }

    public String getSymbol() {
        return symbol;
    }

    public AlertDirection getDirection() {
        return direction;
    }

    public int getWindowMinutes() {
        return windowMinutes;
    }

    public BigDecimal getChangePercent() {
        return changePercent;
    }

    public BigDecimal getReferencePrice() {
        return referencePrice;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public Instant getTriggeredAt() {
        return triggeredAt;
    }
}