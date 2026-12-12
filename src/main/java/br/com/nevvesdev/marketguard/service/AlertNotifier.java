package br.com.nevvesdev.marketguard.service;

import br.com.nevvesdev.marketguard.entity.AlertEvent;

public interface AlertNotifier {

    void send(AlertEvent event);
}