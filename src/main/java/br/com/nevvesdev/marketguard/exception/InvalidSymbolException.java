package br.com.nevvesdev.marketguard.exception;

import br.com.nevvesdev.marketguard.model.AssetType;

public class InvalidSymbolException extends RuntimeException {

    public InvalidSymbolException(AssetType assetType, String symbol) {
        super("Símbolo inválido para " + assetType + ": " + symbol);
    }
}