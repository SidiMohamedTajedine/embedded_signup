package com.example.myproject.service;

import com.example.myproject.service.dto.ProgressStatus;
import com.example.myproject.service.dto.ProgressTracker;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class ProgressTrackerImpl implements ProgressTracker {

    private static final Logger log = LoggerFactory.getLogger(ProgressTrackerImpl.class);
    private final Map<String, ProgressData> progressMap = new ConcurrentHashMap<>();

    private static class ProgressData {

        int total;
        int inserted;
        long startTime;
        boolean completed;

        ProgressData(int total) {
            this.total = total;
            this.inserted = 0;
            this.startTime = System.nanoTime();
            this.completed = false;
        }
    }

    @Override
    public void init(String progressId, int total) {
        progressMap.put(progressId, new ProgressData(total));
        log.info("Initialized progress for {} with total {}", progressId, total);
    }

    @Override
    public void increment(String progressId, int increment) {
        ProgressData data = progressMap.get(progressId);
        if (data != null) {
            synchronized (data) {
                data.inserted += increment;
                log.debug("Progress for {}: {}/{}", progressId, data.inserted, data.total);
            }
        }
    }

    @Override
    public void complete(String progressId) {
        ProgressData data = progressMap.get(progressId);
        if (data != null) {
            synchronized (data) {
                data.completed = true;
                log.info("Completed progress for {}", progressId);
            }
        }
    }

    @Override
    public ProgressStatus getProgress(String progressId) {
        ProgressData data = progressMap.get(progressId);
        if (data == null) {
            return new ProgressStatus(0, 0, 0.0, 0.0, true);
        }
        synchronized (data) {
            double elapsedSeconds = (System.nanoTime() - data.startTime) / 1_000_000_000.0;
            double insertionRate = elapsedSeconds > 0 ? data.inserted / elapsedSeconds : 0.0;

            // Calcul du temps restant estimé
            double remainingItems = data.total - data.inserted;
            double estimatedTimeRemaining = insertionRate > 0 ? remainingItems / insertionRate : 0.0;

            return new ProgressStatus(data.total, data.inserted, insertionRate, estimatedTimeRemaining, data.completed);
        }
    }
}
