package br.com.nevvesdev.marketguard.exception;

public class MarketDataUnavailableException extends MarketDataException {

    public MarketDataUnavailableException(String source, String message) {
        super(source, message);
    }

    public MarketDataUnavailableException(String source, String message, Throwable cause) {
        super(source, message, cause);
    }
}