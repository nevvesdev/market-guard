package br.com.nevvesdev.marketguard.exception;

import java.time.Duration;
import java.util.Optional;

public class MarketDataRateLimitException extends MarketDataException {

    private final Duration retryAfter;

    public MarketDataRateLimitException(String source, Duration retryAfter) {
        super(source, "O provedor " + source + " recusou a requisição por excesso de uso");
        this.retryAfter = retryAfter;
    }

    public Optional<Duration> retryAfter() {
        return Optional.ofNullable(retryAfter);
    }
}