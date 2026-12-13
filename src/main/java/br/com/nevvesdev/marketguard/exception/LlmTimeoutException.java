package br.com.nevvesdev.marketguard.exception;

public class LlmTimeoutException extends RuntimeException {

    public LlmTimeoutException(Throwable cause) {
        super("O gateway de LLM não respondeu dentro do tempo limite", cause);
    }
}