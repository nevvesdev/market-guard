package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.model.AssetType;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertEventResponse(
        Long id,
        Long alertRuleId,
        AssetType assetType,
        String symbol,
        AlertDirection direction,
        int windowMinutes,
        BigDecimal changePercent,
        BigDecimal referencePrice,
        BigDecimal currentPrice,
        Instant triggeredAt) {

    public static AlertEventResponse from(AlertEvent event) {
        return new AlertEventResponse(
                event.getId(),
                event.getAlertRuleId(),
                event.getAssetType(),
                event.getSymbol(),
                event.getDirection(),
                event.getWindowMinutes(),
                event.getChangePercent(),
                event.getReferencePrice(),
                event.getCurrentPrice(),
                event.getTriggeredAt());
    }
}