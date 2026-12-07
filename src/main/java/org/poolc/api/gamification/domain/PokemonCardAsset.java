package org.poolc.api.gamification.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "pokemon_card_asset")
public class PokemonCardAsset {
    @Id
    @Column(name = "card_id", length = 100)
    private String cardId;

    @Column(name = "source_url", nullable = false, length = 1000)
    private String sourceUrl;

    @Column(name = "image_url", nullable = false, length = 1000)
    private String imageUrl;

    @Column(name = "synced_at", nullable = false)
    private LocalDateTime syncedAt;

    protected PokemonCardAsset() {}

    public PokemonCardAsset(String cardId, String sourceUrl, String imageUrl) {
        this.cardId = cardId;
        this.sourceUrl = sourceUrl;
        this.imageUrl = imageUrl;
        this.syncedAt = LocalDateTime.now();
    }

    public String getCardId() { return cardId; }
    public String getSourceUrl() { return sourceUrl; }
    public String getImageUrl() { return imageUrl; }
}
