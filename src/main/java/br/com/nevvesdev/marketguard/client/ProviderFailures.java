package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.exception.MarketDataException;
import br.com.nevvesdev.marketguard.exception.MarketDataRateLimitException;
import br.com.nevvesdev.marketguard.exception.MarketDataTimeoutException;
import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

final class ProviderFailures {

    private ProviderFailures() {
    }

    static MarketDataException fromStatus(String source, HttpStatusCodeException ex) {
        int status = ex.getStatusCode().value();
        if (status == 429 || status == 418) {
            return new MarketDataRateLimitException(source, retryAfter(ex.getResponseHeaders()));
        }
        return new MarketDataUnavailableException(
                source, "O provedor " + source + " respondeu com erro " + status, ex);
    }

    static MarketDataException fromIo(String source, ResourceAccessException ex) {
        if (isTimeout(ex)) {
            return new MarketDataTimeoutException(source, ex);
        }
        return new MarketDataUnavailableException(
                source, "Falha de comunicação com o provedor " + source, ex);
    }

    static MarketDataException fromOther(String source, RestClientException ex) {
        return new MarketDataUnavailableException(
                source, "Resposta inválida do provedor " + source, ex);
    }

    private static Duration retryAfter(HttpHeaders headers) {
        if (headers == null) {
            return null;
        }
        String value = headers.getFirst(HttpHeaders.RETRY_AFTER);
        if (value == null) {
            return null;
        }
        try {
            long seconds = Long.parseLong(value.strip());
            return seconds > 0 ? Duration.ofSeconds(seconds) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static boolean isTimeout(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof HttpTimeoutException || current instanceof SocketTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}