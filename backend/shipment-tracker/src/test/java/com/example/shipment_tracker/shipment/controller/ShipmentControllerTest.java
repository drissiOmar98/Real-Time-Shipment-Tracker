package com.example.shipment_tracker.shipment.controller;

import com.example.shipment_tracker.exception.BusinessException;
import com.example.shipment_tracker.exception.ErrorCode;
import com.example.shipment_tracker.shipment.dto.response.ShipmentResponse;
import com.example.shipment_tracker.shipment.model.ShipmentStatus;
import com.example.shipment_tracker.shipment.service.ShipmentService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShipmentController.class)
class ShipmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShipmentService shipmentService;

    // ADAPT: a body that passes the validation of CreateShipmentRequest
    private static final String VALID_CREATE_JSON = """
            {
              "origin": "Tunis",
              "destination": "Paris"
            }
            """;

    // ADAPT: the fields of your ShipmentResponse
    private ShipmentResponse sampleResponse() {
        return ShipmentResponse.builder()
                .id(1L)
                .trackingNumber("TRK-AAAA1111")
                .status(ShipmentStatus.ORDER_PLACED)
                .build();
    }

    // ---------- POST /api/shipments ----------

    @Test
    void createShipment_returns201() throws Exception {
        when(shipmentService.createShipment(any())).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CREATE_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingNumber").value("TRK-AAAA1111"));
    }

    @Test
    void createShipment_invalidBody_returns400WithValidationErrors() throws Exception {
        mockMvc.perform(post("/api/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").isNotEmpty());
    }

    @Test
    void createShipment_duplicateTrackingNumber_returns409() throws Exception {
        when(shipmentService.createShipment(any()))
                .thenThrow(new BusinessException(ErrorCode.TRACKING_NUMBER_ALREADY_EXISTS, "TRK-1"));

        mockMvc.perform(post("/api/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CREATE_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR_TRACKING_NUMBER_EXISTS"));
    }

    // ---------- GET ----------

    @Test
    void getAllShipments_returns200() throws Exception {
        when(shipmentService.getAllShipments()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/shipments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].trackingNumber").value("TRK-AAAA1111"));
    }

    @Test
    void getShipmentById_returns200() throws Exception {
        when(shipmentService.getShipmentById(1L)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/shipments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getShipmentById_notFound_returns404() throws Exception {
        when(shipmentService.getShipmentById(99L))
                .thenThrow(new EntityNotFoundException("Shipment not found with ID: 99"));

        mockMvc.perform(get("/api/shipments/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Shipment not found with ID: 99"));
    }

    @Test
    void getShipmentByTrackingNumber_returns200() throws Exception {
        when(shipmentService.getShipmentByTrackingNumber("TRK-AAAA1111")).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/shipments/tracking/TRK-AAAA1111"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value("TRK-AAAA1111"));
    }

    // ---------- PATCH /{id}/status ----------

    @Test
    void updateShipmentStatus_returns200() throws Exception {
        when(shipmentService.updateShipmentStatus(any(), eq(1L))).thenReturn(sampleResponse());

        mockMvc.perform(patch("/api/shipments/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_TRANSIT", "currentLocation": "Tunis"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void updateShipmentStatus_missingStatus_returns400() throws Exception {
        mockMvc.perform(patch("/api/shipments/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- DELETE ----------

    @Test
    void deleteShipment_returns204() throws Exception {
        mockMvc.perform(delete("/api/shipments/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(shipmentService).deleteShipment(1L);
    }

    @Test
    void deleteShipment_notFound_returns404() throws Exception {
        doThrow(new EntityNotFoundException("Shipment not found with ID: 99"))
                .when(shipmentService).deleteShipment(99L);

        mockMvc.perform(delete("/api/shipments/99"))
                .andExpect(status().isNotFound());
    }

    // ---------- catch-all handler ----------

    @Test
    void unexpectedException_returns500WithInternalCode() throws Exception {
        when(shipmentService.getAllShipments()).thenThrow(new IllegalStateException("boom"));

        mockMvc.perform(get("/api/shipments"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_EXCEPTION"));
    }
}