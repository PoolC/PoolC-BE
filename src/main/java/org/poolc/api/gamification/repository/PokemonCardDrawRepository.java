package org.poolc.api.gamification.repository;

import org.poolc.api.gamification.domain.PokemonCardDraw;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PokemonCardDrawRepository extends JpaRepository<PokemonCardDraw, Long> {
    @Query("select d from PokemonCardDraw d where d.member.UUID = :memberUuid order by d.id desc")
    List<PokemonCardDraw> findAllByMemberUuid(@Param("memberUuid") String memberUuid);
}
