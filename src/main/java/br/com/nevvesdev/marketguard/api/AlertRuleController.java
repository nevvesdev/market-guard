package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.AlertRule;
import br.com.nevvesdev.marketguard.service.AlertRuleService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/alert-rules")
public class AlertRuleController {

    private final AlertRuleService service;

    public AlertRuleController(AlertRuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<AlertRuleResponse> list() {
        return service.list().stream().map(AlertRuleResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<AlertRuleResponse> create(@Valid @RequestBody AlertRuleRequest request) {
        AlertRule rule = service.create(
                request.watchlistItemId(),
                request.direction(),
                request.thresholdPercent(),
                request.windowMinutes(),
                request.cooldownMinutes());
        return ResponseEntity
                .created(URI.create("/api/v1/alert-rules/" + rule.getId()))
                .body(AlertRuleResponse.from(rule));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id) {
        service.remove(id);
        return ResponseEntity.noContent().build();
    }
}