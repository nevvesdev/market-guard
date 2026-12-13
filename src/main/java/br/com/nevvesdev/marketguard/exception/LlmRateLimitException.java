package br.com.nevvesdev.marketguard.exception;

import java.time.Duration;
import java.util.Optional;

public class LlmRateLimitException extends RuntimeException {

    private final Duration retryAfter;

    public LlmRateLimitException(Duration retryAfter) {
        super("O gateway de LLM recusou a requisição por excesso de uso");
        this.retryAfter = retryAfter;
    }

    public Optional<Duration> retryAfter() {
        return Optional.ofNullable(retryAfter);
    }
}