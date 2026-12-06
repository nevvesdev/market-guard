package br.com.nevvesdev.marketguard.repository;

import br.com.nevvesdev.marketguard.entity.WatchlistItem;
import br.com.nevvesdev.marketguard.model.AssetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WatchlistRepository extends JpaRepository<WatchlistItem, Long> {

    boolean existsByAssetTypeAndSymbol(AssetType assetType, String symbol);

    List<WatchlistItem> findAllByOrderByCreatedAtAsc();
}