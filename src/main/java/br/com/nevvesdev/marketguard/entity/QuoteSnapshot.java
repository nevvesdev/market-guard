package br.com.nevvesdev.marketguard.entity;

import br.com.nevvesdev.marketguard.model.AssetType;
import br.com.nevvesdev.marketguard.model.Quote;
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
@Table(name = "quote_snapshot")
public class QuoteSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_type", nullable = false, length = 10)
    private AssetType assetType;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(nullable = false, precision = 24, scale = 8)
    private BigDecimal price;

    @Column(name = "change_percent", precision = 24, scale = 8)
    private BigDecimal changePercent;

    @Column(precision = 24, scale = 8)
    private BigDecimal high;

    @Column(precision = 24, scale = 8)
    private BigDecimal low;

    @Column(precision = 32, scale = 8)
    private BigDecimal volume;

    @Column(nullable = false, length = 20)
    private String source;

    @Column(name = "market_time")
    private Instant marketTime;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    protected QuoteSnapshot() {
    }

    private QuoteSnapshot(AssetType assetType, String symbol, Quote quote) {
        this.assetType = assetType;
        this.symbol = symbol;
        this.price = quote.price();
        this.changePercent = quote.changePercent();
        this.high = quote.high();
        this.low = quote.low();
        this.volume = quote.volume();
        this.source = quote.source();
        this.marketTime = quote.marketTime();
        this.fetchedAt = quote.fetchedAt();
    }

    public static QuoteSnapshot of(AssetType assetType, String symbol, Quote quote) {
        return new QuoteSnapshot(assetType, symbol, quote);
    }

    public Long getId() {
        return id;
    }

    public AssetType getAssetType() {
        return assetType;
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getChangePercent() {
        return changePercent;
    }

    public BigDecimal getHigh() {
        return high;
    }

    public BigDecimal getLow() {
        return low;
    }

    public BigDecimal getVolume() {
        return volume;
    }

    public String getSource() {
        return source;
    }

    public Instant getMarketTime() {
        return marketTime;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }
}