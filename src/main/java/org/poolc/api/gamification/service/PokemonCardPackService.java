package org.poolc.api.gamification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.poolc.api.common.exception.ConflictException;
import org.poolc.api.gamification.domain.CardPackTransaction;
import org.poolc.api.gamification.domain.PokemonCardCatalogCache;
import org.poolc.api.gamification.domain.PokemonCardDraw;
import org.poolc.api.gamification.dto.PokemonCardCollectionPageResponse;
import org.poolc.api.gamification.dto.PokemonCardPackOpenResponse;
import org.poolc.api.gamification.dto.PokemonCardResponse;
import org.poolc.api.gamification.repository.CardPackTransactionRepository;
import org.poolc.api.gamification.repository.PokemonCardCatalogCacheRepository;
import org.poolc.api.gamification.repository.PokemonCardAssetRepository;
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
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PokemonCardPackService {
    private static final int CARDS_PER_PACK = 5;
    private static final int MAX_PAGE_SIZE = 200;
    private static final long CATALOG_CACHE_ID = 1L;
    private static final long CATALOG_TTL_MILLIS = 6 * 60 * 60 * 1000L;
    private static final Random RANDOM = new Random();
    private static final Map<String, String> CARD_RARITY_GROUPS = createRarityGroups();
    private final CardPackTransactionRepository packRepository;
    private final PokemonCardDrawRepository cardRepository;
    private final PokemonCardCatalogCacheRepository catalogCacheRepository;
    private final PokemonCardAssetRepository cardAssetRepository;
    private final MemberRepository memberRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper;
    @Value("${gamification.tcgdex.graphql-url:https://api.tcgdex.net/v2/graphql}") private String tcgdexGraphqlUrl;
    private volatile List<CardData> catalog;
    private volatile Map<String, List<CardData>> catalogFilterIndex = Collections.emptyMap();
    private volatile Map<String, CardData> catalogById = Collections.emptyMap();
    private volatile Map<String, Integer> catalogOrder = Collections.emptyMap();
    private volatile long catalogLoadedAt;

    public PokemonCardPackService(CardPackTransactionRepository packRepository, PokemonCardDrawRepository cardRepository,
                                  PokemonCardCatalogCacheRepository catalogCacheRepository, PokemonCardAssetRepository cardAssetRepository,
                                  MemberRepository memberRepository,
                                  ObjectMapper objectMapper) {
        this.packRepository = packRepository;
        this.cardRepository = cardRepository;
        this.catalogCacheRepository = catalogCacheRepository;
        this.cardAssetRepository = cardAssetRepository;
        this.memberRepository = memberRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public long getPackBalance(Member member) { return packRepository.getBalance(member.getUUID()); }

    public PokemonCardCollectionPageResponse getCollection(Member member, int offset, int limit,
                                                             boolean ownedOnly, String rarityGroup, String category) {
        getCatalog();
        Set<String> ownedCardIds = cardRepository.findDistinctCardIdsByMemberUuid(member.getUUID());
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.min(Math.max(1, limit), MAX_PAGE_SIZE);
        String normalizedRarityGroup = rarityGroup == null ? "ALL" : rarityGroup.toUpperCase(Locale.ROOT);
        String normalizedCategory = category == null ? "ALL" : category;

        List<CardData> filtered;
        if (ownedOnly) {
            filtered = ownedCardIds.stream()
                    .map(catalogById::get)
                    .filter(Objects::nonNull)
                    .filter(card -> matchesCategory(card, normalizedCategory))
                    .filter(card -> matchesRarityGroup(card, normalizedRarityGroup))
                    .sorted(Comparator.comparingInt(card -> catalogOrder.getOrDefault(card.id, Integer.MAX_VALUE)))
                    .collect(Collectors.toList());
        } else {
            filtered = catalogFilterIndex.getOrDefault(filterIndexKey(normalizedCategory, normalizedRarityGroup), Collections.emptyList());
        }
        int start = Math.min(safeOffset, filtered.size());
        int end = Math.min(start + safeLimit, filtered.size());
        List<CardData> pageCards = filtered.subList(start, end);
        Map<String, String> localImages = localImagesFor(pageCards);
        List<PokemonCardResponse> items = pageCards.stream()
                .map(card -> toResponse(card, ownedCardIds.contains(card.id) ? 1 : 0, localImages.getOrDefault(card.id, card.imageUrl)))
                .collect(Collectors.toList());
        int ownedTotal = (int) ownedCardIds.stream().filter(catalogById::containsKey).count();
        return new PokemonCardCollectionPageResponse(items, filtered.size(), catalog.size(), ownedTotal, safeOffset, safeLimit);
    }

    public Map<String, String> getImageSyncSources() {
        return getCatalog().stream().filter(card -> card.imageUrl != null)
                .collect(Collectors.toMap(card -> card.id, card -> card.imageUrl, (first, ignored) -> first, LinkedHashMap::new));
    }

    @Transactional
    public PokemonCardPackOpenResponse openPack(Member authenticatedMember) {
        List<CardData> cards = getCatalog();
        Member member = memberRepository.findByUUIDForUpdate(authenticatedMember.getUUID())
                .orElseThrow(() -> new NoSuchElementException("회원을 찾을 수 없습니다."));
        if (packRepository.getBalance(member.getUUID()) < 1) throw new ConflictException("보유한 카드팩이 없습니다.");

        Set<String> ownedCardIds = cardRepository.findDistinctCardIdsByMemberUuid(member.getUUID());
        List<CardData> availableCards = cards.stream()
                .filter(card -> !ownedCardIds.contains(card.id))
                .collect(Collectors.toList());
        if (availableCards.isEmpty()) throw new ConflictException("모든 포켓몬 카드를 모았습니다.");

        Collections.shuffle(availableCards, RANDOM);
        int cardsToOpen = Math.min(CARDS_PER_PACK, availableCards.size());
        List<CardData> selectedCards = availableCards.subList(0, cardsToOpen);
        Map<String, String> localImages = localImagesFor(selectedCards);
        String openingId = UUID.randomUUID().toString();
        packRepository.save(new CardPackTransaction(member, -1, "CARD_PACK_OPEN", openingId));
        List<PokemonCardResponse> opened = new ArrayList<>();
        for (int i = 0; i < cardsToOpen; i++) {
            CardData card = selectedCards.get(i);
            String imageUrl = localImages.getOrDefault(card.id, card.imageUrl);
            cardRepository.save(new PokemonCardDraw(member, card.id, card.name, imageUrl));
            opened.add(toResponse(card, 1, imageUrl));
        }
        return new PokemonCardPackOpenResponse(packRepository.getBalance(member.getUUID()), opened);
    }

    public void grantAchievementPacks(Member member, int amount, String sourceId) {
        if (amount > 0) packRepository.save(new CardPackTransaction(member, amount, "ACHIEVEMENT", sourceId));
    }

    private List<CardData> getCatalog() {
        long now = System.currentTimeMillis();
        if (catalog != null && now - catalogLoadedAt < CATALOG_TTL_MILLIS) return catalog;
        synchronized (this) {
            if (catalog != null && now - catalogLoadedAt < CATALOG_TTL_MILLIS) return catalog;

            Optional<PokemonCardCatalogCache> savedCache = catalogCacheRepository.findById(CATALOG_CACHE_ID);
            List<CardData> savedCatalog = savedCache.map(this::parseSavedCatalog).orElse(Collections.emptyList());
            if (!savedCatalog.isEmpty()) {
                long savedAt = savedCache.get().getCachedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                setCatalog(savedCatalog, savedAt);
                if (now - catalogLoadedAt < CATALOG_TTL_MILLIS) return catalog;
            }

            try {
                Map<String, String> request = Collections.singletonMap("query", "{ cards { id name image rarity category } }");
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
                JsonNode response = restTemplate.postForObject(tcgdexGraphqlUrl, new HttpEntity<>(request, headers), JsonNode.class);
                JsonNode cards = response == null ? null : response.path("data").path("cards");
                List<CardData> loaded = parseCatalog(cards);
                if (loaded.isEmpty()) throw new IllegalStateException("TCGdex 카드 목록을 불러오지 못했습니다.");

                setCatalog(loaded, now);
                if (cards != null) {
                    try {
                        catalogCacheRepository.save(new PokemonCardCatalogCache(CATALOG_CACHE_ID, cards.toString(), LocalDateTime.now()));
                    } catch (RuntimeException ignored) {
                        // Keep the in-memory catalog available if persistent cache storage is unavailable.
                    }
                }
                return catalog;
            } catch (RuntimeException exception) {
                if (!savedCatalog.isEmpty()) {
                    catalogLoadedAt = now;
                    return catalog;
                }
                throw exception;
            }
        }
    }

    private List<CardData> parseSavedCatalog(PokemonCardCatalogCache cache) {
        try {
            return parseCatalog(objectMapper.readTree(cache.getCardsJson()));
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private List<CardData> parseCatalog(JsonNode cards) {
        if (cards == null || !cards.isArray()) return Collections.emptyList();
        Map<String, CardData> loaded = new LinkedHashMap<>();
        cards.forEach(card -> {
            String id = card.path("id").asText("");
            String name = card.path("name").asText("");
            String image = card.path("image").asText(null);
            String rarity = card.path("rarity").asText(null);
            String category = card.path("category").asText(null);
            if (!id.isBlank() && !name.isBlank() && image != null && !image.isBlank()) {
                loaded.putIfAbsent(id, new CardData(id, name, image + "/low.webp", rarity, category, rarityGroup(rarity)));
            }
        });
        return new ArrayList<>(loaded.values());
    }

    private Map<String, String> localImagesFor(List<CardData> cards) {
        if (cards.isEmpty()) return Collections.emptyMap();
        return cardAssetRepository.findAllByCardIdIn(cards.stream().map(card -> card.id).collect(Collectors.toList())).stream()
                .collect(Collectors.toMap(asset -> asset.getCardId(), asset -> asset.getImageUrl(), (first, ignored) -> first));
    }

    private PokemonCardResponse toResponse(CardData card, int ownedCount, String imageUrl) {
        return new PokemonCardResponse(card.id, card.name, imageUrl, card.rarity,
                card.category, card.rarityGroup, ownedCount);
    }

    private void setCatalog(List<CardData> cards, long loadedAt) {
        List<CardData> immutableCards = Collections.unmodifiableList(new ArrayList<>(cards));
        Map<String, CardData> byId = new HashMap<>(immutableCards.size());
        Map<String, Integer> order = new HashMap<>(immutableCards.size());
        for (int index = 0; index < immutableCards.size(); index++) {
            CardData card = immutableCards.get(index);
            byId.put(card.id, card);
            order.put(card.id, index);
        }

        List<String> categories = Arrays.asList("ALL", "Pokemon", "Trainer", "Energy");
        List<String> rarityGroups = Arrays.asList("ALL", "BASIC", "RARE", "EPIC", "LEGENDARY", "OTHER");
        Map<String, List<CardData>> filterIndex = new HashMap<>();
        for (String category : categories) {
            for (String rarityGroup : rarityGroups) {
                List<CardData> bucket = immutableCards.stream()
                        .filter(card -> matchesCategory(card, category))
                        .filter(card -> matchesRarityGroup(card, rarityGroup))
                        .collect(Collectors.toList());
                filterIndex.put(filterIndexKey(category, rarityGroup), Collections.unmodifiableList(bucket));
            }
        }

        catalogFilterIndex = Collections.unmodifiableMap(filterIndex);
        catalogById = Collections.unmodifiableMap(byId);
        catalogOrder = Collections.unmodifiableMap(order);
        catalogLoadedAt = loadedAt;
        catalog = immutableCards;
    }

    private static boolean matchesCategory(CardData card, String category) {
        return "ALL".equalsIgnoreCase(category) || category.equalsIgnoreCase(card.category == null ? "" : card.category);
    }

    private static boolean matchesRarityGroup(CardData card, String rarityGroup) {
        return "ALL".equals(rarityGroup) || card.rarityGroup.equals(rarityGroup);
    }

    private static String filterIndexKey(String category, String rarityGroup) {
        return category.toLowerCase(Locale.ROOT) + "|" + rarityGroup.toUpperCase(Locale.ROOT);
    }

    private static String rarityGroup(String rarity) {
        String normalized = rarity == null ? "" : rarity.toLowerCase(Locale.ROOT);
        return CARD_RARITY_GROUPS.getOrDefault(normalized, "OTHER");
    }

    private static Map<String, String> createRarityGroups() {
        Map<String, String> groups = new HashMap<>();
        addRarities(groups, "BASIC", "Common", "Uncommon", "One Diamond", "Two Diamond");
        addRarities(groups, "RARE", "Rare", "Rare Holo", "Rare Holo LV.X", "Rare PRIME", "Holo Rare", "Holo Rare V",
                "Holo Rare VMAX", "Holo Rare VSTAR", "Double rare", "ACE SPEC Rare", "Three Diamond", "Four Diamond");
        addRarities(groups, "EPIC", "Ultra Rare", "Illustration rare", "Full Art Trainer", "Amazing Rare", "Radiant Rare",
                "Shiny rare", "Shiny rare V", "Shiny rare VMAX", "Shiny Ultra Rare", "One Star", "Two Star", "One Shiny", "Two Shiny");
        addRarities(groups, "LEGENDARY", "Special illustration rare", "Secret Rare", "Hyper rare", "Mega Hyper Rare", "Crown", "Three Star");
        return Collections.unmodifiableMap(groups);
    }

    private static void addRarities(Map<String, String> groups, String group, String... rarities) {
        for (String rarity : rarities) groups.put(rarity.toLowerCase(Locale.ROOT), group);
    }

    private static class CardData {
        private final String id; private final String name; private final String imageUrl; private final String rarity; private final String category; private final String rarityGroup;
        private CardData(String id, String name, String imageUrl, String rarity, String category, String rarityGroup) {
            this.id = id; this.name = name; this.imageUrl = imageUrl; this.rarity = rarity; this.category = category; this.rarityGroup = rarityGroup;
        }
    }
}
