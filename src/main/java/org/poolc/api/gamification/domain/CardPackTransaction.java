package org.poolc.api.gamification.domain;

import org.poolc.api.member.domain.Member;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "card_pack_transaction")
@SequenceGenerator(name = "CARD_PACK_TRANSACTION_SEQ", sequenceName = "CARD_PACK_TRANSACTION_SEQ")
public class CardPackTransaction {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "CARD_PACK_TRANSACTION_SEQ")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "member_uuid", nullable = false, referencedColumnName = "UUID")
    private Member member;
    @Column(nullable = false) private int amount;
    @Column(name = "source_type", nullable = false, length = 40) private String sourceType;
    @Column(name = "source_id", nullable = false, length = 100) private String sourceId;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    protected CardPackTransaction() {}
    public CardPackTransaction(Member member, int amount, String sourceType, String sourceId) {
        this.member = member; this.amount = amount; this.sourceType = sourceType; this.sourceId = sourceId; this.createdAt = LocalDateTime.now();
    }
}
