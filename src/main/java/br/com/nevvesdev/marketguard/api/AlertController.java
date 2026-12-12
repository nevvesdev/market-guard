package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.service.AlertRuleService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertRuleService service;

    public AlertController(AlertRuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<AlertEventResponse> recent(@RequestParam(defaultValue = "20") @Min(1) @Max(200) int limit) {
        return service.recentEvents(limit).stream().map(AlertEventResponse::from).toList();
    }
}