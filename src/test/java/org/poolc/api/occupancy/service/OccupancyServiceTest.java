package org.poolc.api.occupancy.service;

import org.junit.jupiter.api.Test;
import org.poolc.api.occupancy.dto.OccupancyReport;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class OccupancyServiceTest {
    private final MutableClock clock = new MutableClock();
    private final OccupancyService service = new OccupancyService("test-key", clock);

    private OccupancyReport sample(int count) {
        return new OccupancyReport("ok", OffsetDateTime.now(clock), count);
    }

    @Test
    void startsUnknownAndKeepsZeroAsARealCount() {
        assertEquals("unknown", service.snapshot().getStatus());
        assertNull(service.snapshot().getCountedDevices());
        service.report("test-key", sample(0));
        assertEquals("ok", service.snapshot().getStatus());
        assertEquals(0, service.snapshot().getCountedDevices());
    }

    @Test
    void missingOrWrongKeyCannotUpdateSample() {
        assertThrows(ResponseStatusException.class, () -> service.report(null, sample(9)));
        assertThrows(ResponseStatusException.class, () -> service.report("wrong", sample(9)));
        assertEquals("unknown", service.snapshot().getStatus());
    }

    @Test
    void failureClearsCountImmediatelyAndRecoveryWorks() {
        service.report("test-key", sample(9));
        service.report("test-key", new OccupancyReport("unknown", OffsetDateTime.now(clock), null));
        assertNull(service.snapshot().getCountedDevices());
        service.report("test-key", sample(4));
        assertEquals(4, service.snapshot().getCountedDevices());
    }

    @Test
    void stopsShowingCountWhenReportsStop() {
        service.report("test-key", sample(9));
        clock.now = clock.now.plusSeconds(181);
        assertEquals("unknown", service.snapshot().getStatus());
        assertNull(service.snapshot().getCountedDevices());
        assertNotNull(service.snapshot().getObservedAt());
    }

    @Test
    void rejectsInvalidStaleFutureAndOutOfOrderSamples() {
        assertThrows(IllegalArgumentException.class, () -> service.report("test-key", sample(-1)));
        assertThrows(IllegalArgumentException.class, () -> service.report("test-key", new OccupancyReport("ok", null, 9)));
        for (int offset : new int[]{-181, 31}) {
            OccupancyReport report = sample(9);
            report.setObservedAt(report.getObservedAt().plusSeconds(offset));
            assertThrows(IllegalArgumentException.class, () -> service.report("test-key", report));
        }
        service.report("test-key", sample(9));
        OccupancyReport older = sample(8);
        older.setObservedAt(older.getObservedAt().minusSeconds(1));
        assertThrows(IllegalArgumentException.class, () -> service.report("test-key", older));
        assertEquals(9, service.snapshot().getCountedDevices());
    }

    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-18T06:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }
}
