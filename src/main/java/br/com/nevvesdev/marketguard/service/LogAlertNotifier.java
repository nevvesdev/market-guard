package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LogAlertNotifier implements AlertNotifier {

    private static final Logger log = LoggerFactory.getLogger(LogAlertNotifier.class);

    @Override
    public void send(AlertEvent event) {
        log.warn("ALERTA {} {}: variação de {}% em {} min (referência {}, atual {})",
                event.getAssetType(),
                event.getSymbol(),
                event.getChangePercent().toPlainString(),
                event.getWindowMinutes(),
                event.getReferencePrice().toPlainString(),
                event.getCurrentPrice().toPlainString());
    }
}