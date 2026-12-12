package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.model.AlertDirection;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AlertRuleRequest(
        @NotNull Long watchlistItemId,
        @NotNull AlertDirection direction,
        @NotNull @DecimalMin("0.0001") @DecimalMax("100") BigDecimal thresholdPercent,
        @NotNull @Min(1) @Max(1440) Integer windowMinutes,
        @NotNull @Min(0) @Max(10080) Integer cooldownMinutes) {
}