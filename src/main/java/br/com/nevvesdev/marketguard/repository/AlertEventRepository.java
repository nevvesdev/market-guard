package br.com.nevvesdev.marketguard.repository;

import br.com.nevvesdev.marketguard.entity.AlertEvent;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertEventRepository extends JpaRepository<AlertEvent, Long> {

    List<AlertEvent> findAllByOrderByTriggeredAtDesc(Limit limit);
}