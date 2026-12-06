package org.poolc.api.gamification.dto;

import org.poolc.api.gamification.domain.PokemonCardDraw;

public class PokemonCardResponse {
    private final String cardId;
    private final String name;
    private final String imageUrl;
    private final String rarity;
    private final String category;
    private final int ownedCount;
    public PokemonCardResponse(String cardId, String name, String imageUrl, String rarity, String category, int ownedCount) {
        this.cardId = cardId; this.name = name; this.imageUrl = imageUrl; this.rarity = rarity; this.category = category; this.ownedCount = ownedCount;
    }
    public String getCardId() { return cardId; }
    public String getName() { return name; }
    public String getImageUrl() { return imageUrl; }
    public String getRarity() { return rarity; }
    public String getCategory() { return category; }
    public int getOwnedCount() { return ownedCount; }
}
