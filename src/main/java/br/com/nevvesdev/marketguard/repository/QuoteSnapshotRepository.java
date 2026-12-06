package br.com.nevvesdev.marketguard.repository;

import br.com.nevvesdev.marketguard.entity.QuoteSnapshot;
import br.com.nevvesdev.marketguard.model.AssetType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuoteSnapshotRepository extends JpaRepository<QuoteSnapshot, Long> {

    List<QuoteSnapshot> findByAssetTypeAndSymbolOrderByFetchedAtDesc(AssetType assetType, String symbol, Limit limit);
}