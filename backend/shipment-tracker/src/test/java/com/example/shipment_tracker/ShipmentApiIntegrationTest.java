package com.example.shipment_tracker;

import com.example.shipment_tracker.shipment.repository.ShipmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full stack: controller -> service -> mapper -> repository -> PostgreSQL (Testcontainers + Flyway).
 * Each test is rolled back, so tests do not affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@Transactional
class ShipmentApiIntegrationTest {

    // ADAPT: a body that passes the validation of CreateShipmentRequest
    private static final String CREATE_JSON = """
            {
              "origin": "Tunis",
              "destination": "Paris"
            }
            """;

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ShipmentRepository repository;

    @Test
    void shipmentLifecycle_create_read_updateStatus_delete() throws Exception {
        // CREATE
        String createBody = mockMvc.perform(post("/api/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ORDER_PLACED"))
                .andReturn().getResponse().getContentAsString();

        JsonNode created = mapper.readTree(createBody);
        long id = created.get("id").asLong();
        String trackingNumber = created.get("trackingNumber").asText();

        assertThat(trackingNumber).matches("TRK-[0-9A-F]{8}");
        assertThat(repository.existsByTrackingNumber(trackingNumber)).isTrue();

        // READ by id and by tracking number
        mockMvc.perform(get("/api/shipments/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value(trackingNumber));

        mockMvc.perform(get("/api/shipments/tracking/{tn}", trackingNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        // UPDATE STATUS
        mockMvc.perform(patch("/api/shipments/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_TRANSIT", "currentLocation": "Tunis"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"));

        // DELETE
        mockMvc.perform(delete("/api/shipments/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/shipments/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void getUnknownShipment_returns404() throws Exception {
        mockMvc.perform(get("/api/shipments/{id}", 999_999))
                .andExpect(status().isNotFound());
    }

    @Test
    void createShipment_withInvalidBody_returns400() throws Exception {
        mockMvc.perform(post("/api/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}