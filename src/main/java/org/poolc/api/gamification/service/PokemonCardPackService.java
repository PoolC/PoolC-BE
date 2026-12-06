package org.poolc.api.gamification.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.poolc.api.common.exception.ConflictException;
import org.poolc.api.gamification.domain.CardPackTransaction;
import org.poolc.api.gamification.domain.PokemonCardDraw;
import org.poolc.api.gamification.dto.PokemonCardPackOpenResponse;
import org.poolc.api.gamification.dto.PokemonCardResponse;
import org.poolc.api.gamification.repository.CardPackTransactionRepository;
import org.poolc.api.gamification.repository.PokemonCardDrawRepository;
import org.poolc.api.member.domain.Member;
import org.poolc.api.member.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PokemonCardPackService {
    private static final int CARDS_PER_PACK = 5;
    private static final Random RANDOM = new Random();
    private final CardPackTransactionRepository packRepository;
    private final PokemonCardDrawRepository cardRepository;
    private final MemberRepository memberRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    @Value("${gamification.tcgdex.graphql-url:https://api.tcgdex.net/v2/graphql}") private String tcgdexGraphqlUrl;
    private volatile List<CardData> catalog;
    private volatile long catalogLoadedAt;

    public PokemonCardPackService(CardPackTransactionRepository packRepository, PokemonCardDrawRepository cardRepository, MemberRepository memberRepository) {
        this.packRepository = packRepository; this.cardRepository = cardRepository; this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public long getPackBalance(Member member) { return packRepository.getBalance(member.getUUID()); }

    @Transactional(readOnly = true)
    public List<PokemonCardResponse> getCollection(Member member) {
        Map<String, Integer> ownedCounts = cardRepository.findAllByMemberUuid(member.getUUID()).stream()
                .collect(Collectors.groupingBy(PokemonCardDraw::getCardId, Collectors.summingInt(card -> 1)));
        return getCatalog().stream()
                .map(card -> new PokemonCardResponse(card.id, card.name, card.imageUrl,
                        card.rarity, card.category, ownedCounts.getOrDefault(card.id, 0)))
                .collect(Collectors.toList());
    }

    @Transactional
    public PokemonCardPackOpenResponse openPack(Member authenticatedMember) {
        List<CardData> cards = getCatalog();
        Member member = memberRepository.findByUUIDForUpdate(authenticatedMember.getUUID())
                .orElseThrow(() -> new NoSuchElementException("회원을 찾을 수 없습니다."));
        if (packRepository.getBalance(member.getUUID()) < 1) throw new ConflictException("보유한 카드팩이 없습니다.");

        Set<String> ownedCardIds = cardRepository.findAllByMemberUuid(member.getUUID()).stream()
                .map(PokemonCardDraw::getCardId)
                .collect(Collectors.toSet());
        List<CardData> availableCards = cards.stream()
                .filter(card -> !ownedCardIds.contains(card.id))
                .collect(Collectors.toList());
        if (availableCards.isEmpty()) throw new ConflictException("모든 포켓몬 카드를 모았습니다.");

        Collections.shuffle(availableCards, RANDOM);
        int cardsToOpen = Math.min(CARDS_PER_PACK, availableCards.size());
        String openingId = UUID.randomUUID().toString();
        packRepository.save(new CardPackTransaction(member, -1, "CARD_PACK_OPEN", openingId));
        List<PokemonCardResponse> opened = new ArrayList<>();
        for (int i = 0; i < cardsToOpen; i++) {
            CardData card = availableCards.get(i);
            cardRepository.save(new PokemonCardDraw(member, card.id, card.name, card.imageUrl));
            opened.add(new PokemonCardResponse(card.id, card.name, card.imageUrl, card.rarity, card.category, 1));
        }
        return new PokemonCardPackOpenResponse(packRepository.getBalance(member.getUUID()), opened);
    }

    public void grantAchievementPacks(Member member, int amount, String sourceId) {
        if (amount > 0) packRepository.save(new CardPackTransaction(member, amount, "ACHIEVEMENT", sourceId));
    }

    private List<CardData> getCatalog() {
        long now = System.currentTimeMillis();
        if (catalog != null && now - catalogLoadedAt < 6 * 60 * 60 * 1000L) return catalog;
        synchronized (this) {
            if (catalog != null && now - catalogLoadedAt < 6 * 60 * 60 * 1000L) return catalog;
            Map<String, String> request = Collections.singletonMap("query", "{ cards { id name image rarity category } }");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
            JsonNode response = restTemplate.postForObject(tcgdexGraphqlUrl, new HttpEntity<>(request, headers), JsonNode.class);
            JsonNode cards = response == null ? null : response.path("data").path("cards");
            Map<String, CardData> loaded = new LinkedHashMap<>();
            if (cards != null && cards.isArray()) cards.forEach(card -> {
                String id = card.path("id").asText("");
                String name = card.path("name").asText("");
                String image = card.path("image").asText(null);
                String rarity = card.path("rarity").asText(null);
                String category = card.path("category").asText(null);
                if (!id.isBlank() && !name.isBlank()) loaded.putIfAbsent(id, new CardData(id, name,
                        image == null || image.isBlank() ? null : image + "/low.webp", rarity, category));
            });
            if (loaded.isEmpty()) throw new IllegalStateException("TCGdex 카드 목록을 불러오지 못했습니다.");
            catalog = Collections.unmodifiableList(new ArrayList<>(loaded.values()));
            catalogLoadedAt = now;
            return catalog;
        }
    }

    private static class CardData {
        private final String id; private final String name; private final String imageUrl; private final String rarity; private final String category;
        private CardData(String id, String name, String imageUrl, String rarity, String category) {
            this.id = id; this.name = name; this.imageUrl = imageUrl; this.rarity = rarity; this.category = category;
        }
    }
}
