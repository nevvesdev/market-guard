package br.com.nevvesdev.marketguard.exception;

import br.com.nevvesdev.marketguard.model.AssetType;

public class DuplicateWatchlistItemException extends RuntimeException {

    public DuplicateWatchlistItemException(AssetType assetType, String symbol) {
        super("O ativo já está na watchlist: " + assetType + " " + symbol);
    }
}