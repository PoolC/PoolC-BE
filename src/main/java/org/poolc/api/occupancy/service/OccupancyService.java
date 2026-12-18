package org.poolc.api.occupancy.service;

import org.poolc.api.occupancy.dto.OccupancyReport;
import org.poolc.api.occupancy.dto.OccupancyResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class OccupancyService {
    private static final Duration MAX_AGE = Duration.ofMinutes(3);
    private final String apiKey;
    private final Clock clock;
    private OccupancyResponse sample = new OccupancyResponse("unknown", null, null);
    private Instant receivedAt;

    @Autowired
    public OccupancyService(@Value("${kubernetes.api.key}") String apiKey) {
        this(apiKey, Clock.systemUTC());
    }

    OccupancyService(String apiKey, Clock clock) {
        this.apiKey = apiKey;
        this.clock = clock;
    }

    public synchronized void report(String suppliedKey, OccupancyReport report) {
        if (apiKey == null || apiKey.isBlank() || suppliedKey == null ||
                !MessageDigest.isEqual(apiKey.getBytes(StandardCharsets.UTF_8),
                        suppliedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (report == null || !("ok".equals(report.getStatus()) || "unknown".equals(report.getStatus()))) {
            throw new IllegalArgumentException("Invalid occupancy status");
        }
        Instant now = clock.instant();
        if ("ok".equals(report.getStatus())) {
            if (report.getObservedAt() == null || report.getCountedDevices() == null || report.getCountedDevices() < 0 ||
                    report.getObservedAt().toInstant().isBefore(now.minus(MAX_AGE)) ||
                    report.getObservedAt().toInstant().isAfter(now.plusSeconds(30))) {
                throw new IllegalArgumentException("Invalid or stale occupancy sample");
            }
            if (sample.getObservedAt() != null && report.getObservedAt().isBefore(sample.getObservedAt())) {
                throw new IllegalArgumentException("Out-of-order occupancy sample");
            }
        } else if (report.getCountedDevices() != null) {
            throw new IllegalArgumentException("Unknown occupancy must not contain a count");
        }
        sample = new OccupancyResponse(report.getStatus(), report.getObservedAt(), report.getCountedDevices());
        receivedAt = now;
    }

    public synchronized OccupancyResponse snapshot() {
        Instant now = clock.instant();
        if (!"ok".equals(sample.getStatus()) || receivedAt == null ||
                receivedAt.isBefore(now.minus(MAX_AGE)) ||
                sample.getObservedAt().toInstant().isBefore(now.minus(MAX_AGE))) {
            return new OccupancyResponse("unknown", sample.getObservedAt(), null);
        }
        return sample;
    }
}
