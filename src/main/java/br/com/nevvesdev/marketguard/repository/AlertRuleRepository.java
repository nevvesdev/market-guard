package br.com.nevvesdev.marketguard.repository;

import br.com.nevvesdev.marketguard.entity.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {

    List<AlertRule> findByWatchlistItemId(Long watchlistItemId);

    List<AlertRule> findAllByOrderByIdAsc();
}