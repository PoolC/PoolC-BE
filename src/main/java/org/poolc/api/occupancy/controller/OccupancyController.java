package org.poolc.api.occupancy.controller;

import lombok.RequiredArgsConstructor;
import org.poolc.api.occupancy.dto.OccupancyReport;
import org.poolc.api.occupancy.dto.OccupancyResponse;
import org.poolc.api.occupancy.service.OccupancyService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class OccupancyController {
    private final OccupancyService occupancyService;

    @GetMapping(value = "/poolc/occupancy", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OccupancyResponse> getOccupancy() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(occupancyService.snapshot());
    }

    @PostMapping(value = "/kubernetes/occupancy", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> reportOccupancy(@RequestHeader(value = "X-API-KEY", required = false) String apiKey,
                                               @RequestBody OccupancyReport report) {
        occupancyService.report(apiKey, report);
        return ResponseEntity.noContent().build();
    }
}
