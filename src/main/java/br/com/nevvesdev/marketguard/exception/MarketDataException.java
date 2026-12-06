package br.com.nevvesdev.marketguard.exception;

public abstract class MarketDataException extends RuntimeException {

    private final String source;

    protected MarketDataException(String source, String message) {
        super(message);
        this.source = source;
    }

    protected MarketDataException(String source, String message, Throwable cause) {
        super(message, cause);
        this.source = source;
    }

    public String source() {
        return source;
    }
}