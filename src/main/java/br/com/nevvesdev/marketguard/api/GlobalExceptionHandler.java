package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.exception.MarketDataException;
import br.com.nevvesdev.marketguard.exception.MarketDataRateLimitException;
import br.com.nevvesdev.marketguard.exception.MarketDataTimeoutException;
import br.com.nevvesdev.marketguard.exception.MarketDataUnavailableException;
import br.com.nevvesdev.marketguard.exception.SymbolNotFoundException;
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
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Ocorreu um erro inesperado");
        problem.setTitle("Erro interno");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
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
}