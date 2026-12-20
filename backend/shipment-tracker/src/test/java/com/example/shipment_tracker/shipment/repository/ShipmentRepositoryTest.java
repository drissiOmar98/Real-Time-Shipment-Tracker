package com.example.shipment_tracker.shipment.repository;

import com.example.shipment_tracker.TestcontainersConfig;
import com.example.shipment_tracker.config.JpaConfiguration; // ADAPT package
import com.example.shipment_tracker.shipment.model.Shipment;
import com.example.shipment_tracker.shipment.model.ShipmentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfig.class, JpaConfiguration.class}) // JpaConfiguration enables auditing (createdAt is NOT NULL)
class ShipmentRepositoryTest {

    @Autowired
    private ShipmentRepository repository;

    private Shipment newShipment(String trackingNumber) {
        Shipment s = new Shipment();
        s.setTrackingNumber(trackingNumber);
        s.setStatus(ShipmentStatus.ORDER_PLACED);
        s.setOrigin("Tunis");
        s.setDestination("Paris");
        return s;
    }
    @Test
    @DisplayName("save generates the id and fills the audit date")
    void save_generatesIdAndAuditFields() {
        Shipment saved = repository.saveAndFlush(newShipment("TRK-AAAA1111"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void findByTrackingNumber_returnsShipment() {
        repository.saveAndFlush(newShipment("TRK-AAAA1111"));

        assertThat(repository.findByTrackingNumber("TRK-AAAA1111"))
                .isPresent()
                .get()
                .extracting(Shipment::getStatus)
                .isEqualTo(ShipmentStatus.ORDER_PLACED);
    }

    @Test
    void findByTrackingNumber_unknownReturnsEmpty() {
        assertThat(repository.findByTrackingNumber("UNKNOWN")).isEmpty();
    }

    @Test
    void existsByTrackingNumber() {
        repository.saveAndFlush(newShipment("TRK-AAAA1111"));

        assertThat(repository.existsByTrackingNumber("TRK-AAAA1111")).isTrue();
        assertThat(repository.existsByTrackingNumber("TRK-ZZZZ9999")).isFalse();
    }

    @Test
    @DisplayName("existsByTrackingNumberAndIdNot ignores the shipment itself but sees other shipments")
    void existsByTrackingNumberAndIdNot() {
        Shipment first = repository.saveAndFlush(newShipment("TRK-AAAA1111"));
        Shipment second = repository.saveAndFlush(newShipment("TRK-BBBB2222"));

        assertThat(repository.existsByTrackingNumberAndIdNot("TRK-AAAA1111", first.getId())).isFalse();
        assertThat(repository.existsByTrackingNumberAndIdNot("TRK-AAAA1111", second.getId())).isTrue();
    }
}