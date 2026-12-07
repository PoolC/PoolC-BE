package org.poolc.api.gamification.dto;

import org.poolc.api.gamification.domain.PokemonCardDraw;

public class PokemonCardResponse {
    private final String cardId;
    private final String name;
    private final String imageUrl;
    private final String rarity;
    private final String category;
    private final String rarityGroup;
    private final int ownedCount;
    public PokemonCardResponse(String cardId, String name, String imageUrl, String rarity, String category, String rarityGroup, int ownedCount) {
        this.cardId = cardId; this.name = name; this.imageUrl = imageUrl; this.rarity = rarity; this.category = category; this.rarityGroup = rarityGroup; this.ownedCount = ownedCount;
    }
    public String getCardId() { return cardId; }
    public String getName() { return name; }
    public String getImageUrl() { return imageUrl; }
    public String getRarity() { return rarity; }
    public String getCategory() { return category; }
    public String getRarityGroup() { return rarityGroup; }
    public int getOwnedCount() { return ownedCount; }
}
