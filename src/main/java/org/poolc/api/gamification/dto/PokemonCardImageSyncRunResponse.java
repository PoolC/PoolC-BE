package org.poolc.api.gamification.dto;

import org.poolc.api.gamification.domain.PokemonCardImageSyncRun;
import org.poolc.api.gamification.domain.SyncStatus;
import java.time.LocalDateTime;

public class PokemonCardImageSyncRunResponse {
    private final Long id;
    private final SyncStatus status;
    private final int processedCount;
    private final int totalCount;
    private final int failedCount;
    private final LocalDateTime startedAt;
    private final LocalDateTime completedAt;
    private final String message;

    public PokemonCardImageSyncRunResponse(PokemonCardImageSyncRun run) {
        this.id = run.getId();
        this.status = run.getStatus();
        this.processedCount = run.getProcessedCount();
        this.totalCount = run.getTotalCount();
        this.failedCount = run.getFailedCount();
        this.startedAt = run.getStartedAt();
        this.completedAt = run.getCompletedAt();
        this.message = run.getMessage();
    }

    public Long getId() { return id; }
    public SyncStatus getStatus() { return status; }
    public int getProcessedCount() { return processedCount; }
    public int getTotalCount() { return totalCount; }
    public int getFailedCount() { return failedCount; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getMessage() { return message; }
}
