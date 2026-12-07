package org.poolc.api.gamification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.poolc.api.common.exception.ConflictException;
import org.poolc.api.gamification.domain.PokemonCardAsset;
import org.poolc.api.gamification.domain.PokemonCardImageSyncRun;
import org.poolc.api.gamification.domain.SyncStatus;
import org.poolc.api.gamification.repository.PokemonCardAssetRepository;
import org.poolc.api.gamification.repository.PokemonCardImageSyncRunRepository;
import org.springframework.stereotype.Service;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PokemonCardImageSyncService {
    private static final int DOWNLOAD_CONCURRENCY = 8;
    private static final int SAVE_BATCH_SIZE = 40;

    private final PokemonCardImageSyncRunRepository runRepository;
    private final PokemonCardAssetRepository assetRepository;
    private final PokemonCardPackService cardPackService;
    private final PokemonAssetStorage assetStorage;

    public synchronized PokemonCardImageSyncRun startSync() {
        runRepository.findTopByOrderByStartedAtDesc()
                .filter(run -> run.getStatus() == SyncStatus.RUNNING)
                .ifPresent(run -> { throw new ConflictException("이미 카드 이미지 동기화가 진행 중입니다."); });

        Map<String, String> sources = cardPackService.getImageSyncSources();
        Map<String, String> cachedSources = assetRepository.findAll().stream()
                .collect(Collectors.toMap(PokemonCardAsset::getCardId, PokemonCardAsset::getSourceUrl, (first, ignored) -> first));
        int pendingCount = (int) sources.entrySet().stream()
                .filter(entry -> !entry.getValue().equals(cachedSources.get(entry.getKey())))
                .count();
        return runRepository.saveAndFlush(new PokemonCardImageSyncRun(pendingCount));
    }

    public Optional<PokemonCardImageSyncRun> getLatestRun() {
        return runRepository.findTopByOrderByStartedAtDesc();
    }

    public void synchronize(Long runId) {
        ExecutorService executor = Executors.newFixedThreadPool(DOWNLOAD_CONCURRENCY);
        int processedCount = 0;
        int failedCount = 0;
        try {
            runRepository.findById(runId).orElseThrow(() -> new IllegalStateException("카드 이미지 동기화 실행 정보를 찾을 수 없습니다."));
            Map<String, String> sources = cardPackService.getImageSyncSources();
            Map<String, String> cachedSources = assetRepository.findAll().stream()
                    .collect(Collectors.toMap(PokemonCardAsset::getCardId, PokemonCardAsset::getSourceUrl, (first, ignored) -> first));
            List<Map.Entry<String, String>> pending = new ArrayList<>();
            sources.forEach((cardId, sourceUrl) -> {
                if (!sourceUrl.equals(cachedSources.get(cardId))) pending.add(new AbstractMap.SimpleImmutableEntry<>(cardId, sourceUrl));
            });

            for (int start = 0; start < pending.size(); start += SAVE_BATCH_SIZE) {
                int end = Math.min(start + SAVE_BATCH_SIZE, pending.size());
                List<Future<PokemonCardAsset>> futures = new ArrayList<>();
                for (int index = start; index < end; index++) {
                    Map.Entry<String, String> entry = pending.get(index);
                    futures.add(executor.submit(() -> new PokemonCardAsset(
                            entry.getKey(), entry.getValue(), assetStorage.synchronizeCard(entry.getKey(), entry.getValue()))));
                }

                List<PokemonCardAsset> successfulAssets = new ArrayList<>();
                for (Future<PokemonCardAsset> future : futures) {
                    try {
                        successfulAssets.add(future.get());
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("카드 이미지 동기화가 중단되었습니다.", exception);
                    } catch (ExecutionException exception) {
                        failedCount++;
                        log.warn("카드 이미지 저장 실패", exception.getCause());
                    }
                    processedCount++;
                }
                if (!successfulAssets.isEmpty()) assetRepository.saveAll(successfulAssets);
                updateProgress(runId, processedCount, failedCount);
            }

            Optional<PokemonCardImageSyncRun> completed = runRepository.findById(runId);
            if (completed.isPresent()) {
                completed.get().complete(processedCount, failedCount);
                runRepository.save(completed.get());
            }
        } catch (Exception exception) {
            log.error("포켓몬 카드 이미지 동기화 실패", exception);
            runRepository.findById(runId).ifPresent(run -> {
                run.fail(exception.getMessage());
                runRepository.save(run);
            });
        } finally {
            executor.shutdownNow();
        }
    }

    private void updateProgress(Long runId, int processedCount, int failedCount) {
        runRepository.findById(runId).ifPresent(run -> {
            run.updateProgress(processedCount, failedCount);
            runRepository.save(run);
        });
    }
}
