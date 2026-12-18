package org.poolc.api.occupancy.dto;

import lombok.Value;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.OffsetDateTime;

@Value
public class OccupancyResponse {
    String status;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    OffsetDateTime observedAt;
    Integer countedDevices;
}
