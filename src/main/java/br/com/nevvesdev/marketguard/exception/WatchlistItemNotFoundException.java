package br.com.nevvesdev.marketguard.exception;

public class WatchlistItemNotFoundException extends RuntimeException {

    public WatchlistItemNotFoundException(Long id) {
        super("Item da watchlist não encontrado: " + id);
    }
}