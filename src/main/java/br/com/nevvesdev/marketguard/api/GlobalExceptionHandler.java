package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.exception.DuplicateWatchlistItemException;
import br.com.nevvesdev.marketguard.exception.InvalidSymbolException;
import br.com.nevvesdev.marketguard.exception.MarketDataException;
import br.com.nevvesdev.marketguard.exception.MarketDataRateLimitException;
import br.com.nevvesdev.marketguard.exception.MarketDataTimeoutException;
import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.exception.AlertRuleNotFoundException;
import br.com.nevvesdev.marketguard.exception.LlmRateLimitException;
import br.com.nevvesdev.marketguard.exception.LlmTimeoutException;
import br.com.nevvesdev.marketguard.exception.LlmUnavailableException;
import br.com.nevvesdev.marketguard.exception.NoMarketDataException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(SymbolNotFoundException.class)
    ResponseEntity<ProblemDetail> handleSymbolNotFound(SymbolNotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, "Ativo não encontrado", ex);
    }

    @ExceptionHandler(InvalidSymbolException.class)
    ResponseEntity<ProblemDetail> handleInvalidSymbol(InvalidSymbolException ex) {
        return plain(HttpStatus.BAD_REQUEST, "Símbolo inválido", ex.getMessage());
    }

    @ExceptionHandler(DuplicateWatchlistItemException.class)
    ResponseEntity<ProblemDetail> handleDuplicate(DuplicateWatchlistItemException ex) {
        return plain(HttpStatus.CONFLICT, "Ativo já monitorado", ex.getMessage());
    }

    @ExceptionHandler(WatchlistItemNotFoundException.class)
    ResponseEntity<ProblemDetail> handleWatchlistItemNotFound(WatchlistItemNotFoundException ex) {
        return plain(HttpStatus.NOT_FOUND, "Item não encontrado na watchlist", ex.getMessage());
    }

    @ExceptionHandler(AlertRuleNotFoundException.class)
    ResponseEntity<ProblemDetail> handleAlertRuleNotFound(AlertRuleNotFoundException ex) {
        return plain(HttpStatus.NOT_FOUND, "Regra de alerta não encontrada", ex.getMessage());
    }

    @ExceptionHandler(NoMarketDataException.class)
    ResponseEntity<ProblemDetail> handleNoMarketData(NoMarketDataException ex) {
        return plain(HttpStatus.CONFLICT, "Sem dados para resumir", ex.getMessage());
    }

    @ExceptionHandler(LlmRateLimitException.class)
    ResponseEntity<ProblemDetail> handleLlmRateLimit(LlmRateLimitException ex) {
        log.warn("Limite do gateway de LLM excedido");
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
        ex.retryAfter().ifPresent(retryAfter ->
                builder.header(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter.toSeconds())));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        problem.setTitle("Limite do gateway de LLM excedido");
        return builder.body(problem);
    }

    @ExceptionHandler(LlmTimeoutException.class)
    ResponseEntity<ProblemDetail> handleLlmTimeout(LlmTimeoutException ex) {
        log.warn("Tempo esgotado ao consultar o gateway de LLM");
        return plain(HttpStatus.GATEWAY_TIMEOUT, "Gateway de LLM não respondeu a tempo", ex.getMessage());
    }

    @ExceptionHandler(LlmUnavailableException.class)
    ResponseEntity<ProblemDetail> handleLlmUnavailable(LlmUnavailableException ex) {
        log.warn("Gateway de LLM indisponível: {}", ex.getMessage());
        return plain(HttpStatus.BAD_GATEWAY, "Gateway de LLM indisponível", ex.getMessage());
    }

    @ExceptionHandler(MarketDataRateLimitException.class)
    ResponseEntity<ProblemDetail> handleRateLimit(MarketDataRateLimitException ex) {
        log.warn("Limite do provedor {} excedido", ex.source());
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
        ex.retryAfter().ifPresent(retryAfter ->
                builder.header(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter.toSeconds())));
        return builder.body(detail(HttpStatus.TOO_MANY_REQUESTS, "Limite do provedor de dados excedido", ex));
    }

    @ExceptionHandler(MarketDataTimeoutException.class)
    ResponseEntity<ProblemDetail> handleTimeout(MarketDataTimeoutException ex) {
        log.warn("Tempo esgotado ao consultar o provedor {}", ex.source());
        return respond(HttpStatus.GATEWAY_TIMEOUT, "Provedor de dados não respondeu a tempo", ex);
    }

    @ExceptionHandler(MarketDataUnavailableException.class)
    ResponseEntity<ProblemDetail> handleUnavailable(MarketDataUnavailableException ex) {
        log.warn("Provedor {} indisponível: {}", ex.source(), ex.getMessage());
        return respond(HttpStatus.BAD_GATEWAY, "Provedor de dados indisponível", ex);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Erro inesperado", ex);
        return plain(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno", "Ocorreu um erro inesperado");
    }

    private ResponseEntity<ProblemDetail> respond(HttpStatus status, String title, MarketDataException ex) {
        return ResponseEntity.status(status).body(detail(status, title, ex));
    }

    private ProblemDetail detail(HttpStatus status, String title, MarketDataException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        problem.setTitle(title);
        problem.setProperty("source", ex.source());
        return problem;
    }

    private ResponseEntity<ProblemDetail> plain(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return ResponseEntity.status(status).body(problem);
    }
}