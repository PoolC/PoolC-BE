package org.poolc.api.gamification.domain;

import lombok.Getter;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "pokemon_card_image_sync_run")
@SequenceGenerator(name = "POKEMON_CARD_IMAGE_SYNC_RUN_SEQ", sequenceName = "POKEMON_CARD_IMAGE_SYNC_RUN_SEQ")
public class PokemonCardImageSyncRun {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "POKEMON_CARD_IMAGE_SYNC_RUN_SEQ")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SyncStatus status;

    @Column(name = "processed_count", nullable = false)
    private int processedCount;

    @Column(name = "total_count", nullable = false)
    private int totalCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(length = 1024)
    private String message;

    protected PokemonCardImageSyncRun() {}

    public PokemonCardImageSyncRun(int totalCount) {
        this.status = SyncStatus.RUNNING;
        this.totalCount = totalCount;
        this.startedAt = LocalDateTime.now();
    }

    public void updateProgress(int processedCount, int failedCount) {
        this.processedCount = processedCount;
        this.failedCount = failedCount;
    }

    public void complete(int processedCount, int failedCount) {
        this.status = failedCount == 0 ? SyncStatus.COMPLETED : SyncStatus.FAILED;
        this.processedCount = processedCount;
        this.failedCount = failedCount;
        this.completedAt = LocalDateTime.now();
        this.message = failedCount == 0 ? null : failedCount + "장의 카드 이미지를 동기화하지 못했습니다. 다시 동기화할 수 있습니다.";
    }

    public void fail(String message) {
        this.status = SyncStatus.FAILED;
        this.completedAt = LocalDateTime.now();
        this.message = message == null ? "카드 이미지 동기화에 실패했습니다." : message.substring(0, Math.min(message.length(), 1024));
    }
}
