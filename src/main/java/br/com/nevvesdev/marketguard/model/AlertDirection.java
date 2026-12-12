package br.com.nevvesdev.marketguard.model;

import java.math.BigDecimal;

public enum AlertDirection {

    DROP,
    RISE,
    ANY;

    public boolean matches(BigDecimal changePercent, BigDecimal threshold) {
        return switch (this) {
            case DROP -> changePercent.negate().compareTo(threshold) >= 0;
            case RISE -> changePercent.compareTo(threshold) >= 0;
            case ANY -> changePercent.abs().compareTo(threshold) >= 0;
        };
    }
}