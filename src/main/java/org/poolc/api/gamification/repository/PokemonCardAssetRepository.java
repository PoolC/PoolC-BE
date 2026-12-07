package org.poolc.api.gamification.repository;

import org.poolc.api.gamification.domain.PokemonCardAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface PokemonCardAssetRepository extends JpaRepository<PokemonCardAsset, String> {
    List<PokemonCardAsset> findAllByCardIdIn(Collection<String> cardIds);

    @Query("select a.cardId from PokemonCardAsset a")
    Set<String> findAllCardIds();
}
