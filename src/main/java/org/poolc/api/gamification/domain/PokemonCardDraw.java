package org.poolc.api.gamification.domain;

import org.poolc.api.member.domain.Member;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pokemon_card_draw")
@SequenceGenerator(name = "POKEMON_CARD_DRAW_SEQ", sequenceName = "POKEMON_CARD_DRAW_SEQ")
public class PokemonCardDraw {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "POKEMON_CARD_DRAW_SEQ")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "member_uuid", nullable = false, referencedColumnName = "UUID")
    private Member member;
    @Column(name = "card_id", nullable = false, length = 100) private String cardId;
    @Column(name = "card_name", nullable = false, length = 200) private String cardName;
    @Column(name = "image_url", length = 500) private String imageUrl;
    @Column(name = "drawn_at", nullable = false) private LocalDateTime drawnAt;
    protected PokemonCardDraw() {}
    public PokemonCardDraw(Member member, String cardId, String cardName, String imageUrl) {
        this.member = member; this.cardId = cardId; this.cardName = cardName; this.imageUrl = imageUrl; this.drawnAt = LocalDateTime.now();
    }
    public String getCardId() { return cardId; }
    public String getCardName() { return cardName; }
    public String getImageUrl() { return imageUrl; }
}
