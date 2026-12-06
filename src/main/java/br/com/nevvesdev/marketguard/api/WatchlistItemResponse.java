package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AssetType;

import java.time.Instant;

public record WatchlistItemResponse(Long id, AssetType assetType, String symbol, Instant createdAt) {

    public static WatchlistItemResponse from(WatchlistItem item) {
        return new WatchlistItemResponse(item.getId(), item.getAssetType(), item.getSymbol(), item.getCreatedAt());
    }
}