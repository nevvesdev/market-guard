package br.com.nevvesdev.marketguard.api;

import br.com.nevvesdev.marketguard.model.AssetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WatchlistRequest(
        @NotNull AssetType assetType,
        @NotBlank @Size(max = 20) String symbol) {
}