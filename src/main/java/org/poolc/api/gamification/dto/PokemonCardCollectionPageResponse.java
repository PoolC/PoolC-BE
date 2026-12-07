package org.poolc.api.gamification.dto;

import java.util.List;

public class PokemonCardCollectionPageResponse {
    private final List<PokemonCardResponse> items;
    private final int total;
    private final int catalogTotal;
    private final int ownedTotal;
    private final int offset;
    private final int limit;

    public PokemonCardCollectionPageResponse(List<PokemonCardResponse> items, int total, int catalogTotal, int ownedTotal, int offset, int limit) {
        this.items = items;
        this.total = total;
        this.catalogTotal = catalogTotal;
        this.ownedTotal = ownedTotal;
        this.offset = offset;
        this.limit = limit;
    }

    public List<PokemonCardResponse> getItems() { return items; }
    public int getTotal() { return total; }
    public int getCatalogTotal() { return catalogTotal; }
    public int getOwnedTotal() { return ownedTotal; }
    public int getOffset() { return offset; }
    public int getLimit() { return limit; }
}
