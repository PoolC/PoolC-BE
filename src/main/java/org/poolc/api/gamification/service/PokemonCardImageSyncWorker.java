package org.poolc.api.gamification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PokemonCardImageSyncWorker {
    private final PokemonCardImageSyncService syncService;

    @Async("cardImageSyncExecutor")
    public void synchronize(Long runId) {
        syncService.synchronize(runId);
    }
}
