package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.service.WatchlistService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/watchlist")
public class WatchlistController {

    private final WatchlistService service;

    public WatchlistController(WatchlistService service) {
        this.service = service;
    }

    @GetMapping
    public List<WatchlistItemResponse> list() {
        return service.list().stream().map(WatchlistItemResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<WatchlistItemResponse> add(@Valid @RequestBody WatchlistRequest request) {
        WatchlistItem item = service.add(request.assetType(), request.symbol());
        return ResponseEntity
                .created(URI.create("/api/v1/watchlist/" + item.getId()))
                .body(WatchlistItemResponse.from(item));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id) {
        service.remove(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/snapshots")
    public List<SnapshotResponse> snapshots(@PathVariable Long id,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(200) int limit) {
        return service.history(id, limit).stream().map(SnapshotResponse::from).toList();
    }
}