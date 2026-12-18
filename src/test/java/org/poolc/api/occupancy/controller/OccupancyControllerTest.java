package org.poolc.api.occupancy.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.poolc.api.occupancy.service.OccupancyService;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.OffsetDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OccupancyControllerTest {
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new OccupancyController(new OccupancyService("test-key"))).build();
    }

    @Test
    void publicReadIsNeverCachedAndStartsUnknown() throws Exception {
        mvc.perform(get("/poolc/occupancy"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.status").value("unknown"))
                .andExpect(jsonPath("$.countedDevices").isEmpty());
    }

    @Test
    void reportsRequireApiKeyAndAcceptIsoTimestamp() throws Exception {
        String report = "{\"status\":\"ok\",\"observedAt\":\"" + OffsetDateTime.now() + "\",\"countedDevices\":9}";
        mvc.perform(post("/kubernetes/occupancy").contentType(MediaType.APPLICATION_JSON).content(report))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/kubernetes/occupancy").header("X-API-KEY", "wrong")
                        .contentType(MediaType.APPLICATION_JSON).content(report))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/kubernetes/occupancy").header("X-API-KEY", "test-key")
                        .contentType(MediaType.APPLICATION_JSON).content(report))
                .andExpect(status().isNoContent());
        mvc.perform(get("/poolc/occupancy"))
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.observedAt").isString())
                .andExpect(jsonPath("$.countedDevices").value(9));
    }
}
