package org.poolc.api.gamification.dto;

import java.util.List;

public class PokemonCardPackOpenResponse {
    private final long cardPackBalance;
    private final List<PokemonCardResponse> cards;
    public PokemonCardPackOpenResponse(long cardPackBalance, List<PokemonCardResponse> cards) {
        this.cardPackBalance = cardPackBalance; this.cards = cards;
    }
    public long getCardPackBalance() { return cardPackBalance; }
    public List<PokemonCardResponse> getCards() { return cards; }
}
