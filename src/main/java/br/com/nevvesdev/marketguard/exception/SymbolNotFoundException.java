package br.com.nevvesdev.marketguard.exception;

public class SymbolNotFoundException extends MarketDataException {

    public SymbolNotFoundException(String source, String symbol) {
        super(source, "Ativo não encontrado: " + symbol);
    }
}