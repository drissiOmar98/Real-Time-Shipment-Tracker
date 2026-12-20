package com.example.shipment_tracker.shipment.mapper;

import com.example.shipment_tracker.shipment.dto.response.ShipmentResponse;
import com.example.shipment_tracker.shipment.model.Shipment;
import com.example.shipment_tracker.shipment.model.ShipmentStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ShipmentMapperTest {

    private final ShipmentMapper mapper = new ShipmentMapperImpl();

    @Test
    void toDto_mapsEntityFields() {
        Shipment s = new Shipment();
        s.setId(1L);
        s.setTrackingNumber("TRK-AAAA1111");
        s.setStatus(ShipmentStatus.IN_TRANSIT);
        s.setCurrentLocation("Tunis");

        ShipmentResponse dto = mapper.toDto(s);

        assertThat(dto.getId()).isEqualTo(1L);                         // ADAPT getters
        assertThat(dto.getTrackingNumber()).isEqualTo("TRK-AAAA1111");
        assertThat(dto.getStatus()).isEqualTo(ShipmentStatus.IN_TRANSIT);
        assertThat(dto.getCurrentLocation()).isEqualTo("Tunis");
    }

    @Test
    void nullInputs_returnNull() {
        assertThat(mapper.toDto(null)).isNull();
        assertThat(mapper.toEntity(null)).isNull();
    }
}