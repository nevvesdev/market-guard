package br.com.nevvesdev.marketguard.exception;

public class AlertRuleNotFoundException extends RuntimeException {

    public AlertRuleNotFoundException(Long id) {
        super("Regra de alerta não encontrada: " + id);
    }
}