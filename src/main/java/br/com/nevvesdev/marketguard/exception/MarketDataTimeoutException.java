package br.com.nevvesdev.marketguard.exception;

public class MarketDataTimeoutException extends MarketDataException {

    public MarketDataTimeoutException(String source, Throwable cause) {
        super(source, "O provedor " + source + " não respondeu dentro do tempo limite", cause);
    }
}