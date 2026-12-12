package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.exception.AlertRuleNotFoundException;
import br.com.nevvesdev.marketguard.exception.WatchlistItemNotFoundException;
import br.com.nevvesdev.marketguard.model.AlertDirection;
import br.com.nevvesdev.marketguard.repository.AlertEventRepository;
import br.com.nevvesdev.marketguard.repository.AlertRuleRepository;
import br.com.nevvesdev.marketguard.repository.WatchlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Limit;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertRuleServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T20:00:00Z");

    private AlertRuleRepository rules;
    private AlertEventRepository events;
    private WatchlistRepository watchlist;
    private AlertRuleService service;

    @BeforeEach
    void setUp() {
        rules = mock(AlertRuleRepository.class);
        events = mock(AlertEventRepository.class);
        watchlist = mock(WatchlistRepository.class);
        service = new AlertRuleService(rules, events, watchlist, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void deveCriarRegraParaItemExistente() {
        when(watchlist.existsById(1L)).thenReturn(true);
        when(rules.save(any(AlertRule.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AlertRule rule = service.create(1L, AlertDirection.DROP, new BigDecimal("3.5"), 60, 30);

        assertThat(rule.getWatchlistItemId()).isEqualTo(1L);
        assertThat(rule.getDirection()).isEqualTo(AlertDirection.DROP);
        assertThat(rule.getThresholdPercent()).isEqualByComparingTo("3.5");
        assertThat(rule.getWindowMinutes()).isEqualTo(60);
        assertThat(rule.getCooldownMinutes()).isEqualTo(30);
        assertThat(rule.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void deveRejeitarRegraParaItemInexistente() {
        when(watchlist.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.create(99L, AlertDirection.ANY, BigDecimal.ONE, 60, 0))
                .isInstanceOf(WatchlistItemNotFoundException.class);

        verify(rules, never()).save(any(AlertRule.class));
    }

    @Test
    void deveRejeitarRemocaoDeRegraInexistente() {
        when(rules.existsById(5L)).thenReturn(false);

        assertThatThrownBy(() -> service.remove(5L)).isInstanceOf(AlertRuleNotFoundException.class);

        verify(rules, never()).deleteById(any());
    }

    @Test
    void deveRemoverRegraExistente() {
        when(rules.existsById(5L)).thenReturn(true);

        service.remove(5L);

        verify(rules).deleteById(5L);
    }

    @Test
    void deveListarEventosRecentesComOLimiteInformado() {
        when(events.findAllByOrderByTriggeredAtDesc(any(Limit.class))).thenReturn(List.of());

        List<AlertEvent> result = service.recentEvents(10);

        assertThat(result).isEmpty();
        verify(events).findAllByOrderByTriggeredAtDesc(any(Limit.class));
    }
}