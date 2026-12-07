package org.poolc.api.gamification.repository;

import org.poolc.api.gamification.domain.PokemonCardImageSyncRun;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PokemonCardImageSyncRunRepository extends JpaRepository<PokemonCardImageSyncRun, Long> {
    Optional<PokemonCardImageSyncRun> findTopByOrderByStartedAtDesc();
}
