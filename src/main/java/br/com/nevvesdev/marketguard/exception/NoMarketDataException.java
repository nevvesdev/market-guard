package br.com.nevvesdev.marketguard.exception;

public class NoMarketDataException extends RuntimeException {

    public NoMarketDataException(Long id) {
        super("Ainda não há cotações coletadas para o item da watchlist " + id);
    }
}