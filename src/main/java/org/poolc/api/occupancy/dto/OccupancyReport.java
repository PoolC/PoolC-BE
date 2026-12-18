package org.poolc.api.occupancy.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OccupancyReport {
    private String status;
    private OffsetDateTime observedAt;
    private Integer countedDevices;
}
