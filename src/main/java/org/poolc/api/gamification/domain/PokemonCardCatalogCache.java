package org.poolc.api.gamification.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "pokemon_card_catalog_cache")
public class PokemonCardCatalogCache {
    @Id
    private Long id;

    @Column(name = "cards_json", nullable = false, columnDefinition = "text")
    private String cardsJson;

    @Column(name = "cached_at", nullable = false)
    private LocalDateTime cachedAt;

    protected PokemonCardCatalogCache() {}

    public PokemonCardCatalogCache(Long id, String cardsJson, LocalDateTime cachedAt) {
        this.id = id;
        this.cardsJson = cardsJson;
        this.cachedAt = cachedAt;
    }

    public String getCardsJson() { return cardsJson; }
    public LocalDateTime getCachedAt() { return cachedAt; }
}
