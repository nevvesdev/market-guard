package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.config.CollectorProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.ZonedDateTime;

@Component
public class MarketSchedule {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final CollectorProperties properties;
    private final Clock clock;

    public MarketSchedule(CollectorProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public boolean isStockMarketOpen() {
        ZonedDateTime now = ZonedDateTime.now(clock).withZoneSameInstant(ZONE);
        DayOfWeek day = now.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            return false;
        }
        int hour = now.getHour();
        return hour >= properties.stockOpenHour() && hour < properties.stockCloseHour();
    }
}