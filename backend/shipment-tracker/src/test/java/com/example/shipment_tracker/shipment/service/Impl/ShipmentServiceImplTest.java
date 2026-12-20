package com.example.shipment_tracker.shipment.service.Impl;

import com.example.shipment_tracker.exception.BusinessException;
import com.example.shipment_tracker.exception.ErrorCode;
import com.example.shipment_tracker.shipment.dto.request.CreateShipmentRequest;
import com.example.shipment_tracker.shipment.dto.request.UpdateStatusRequest;
import com.example.shipment_tracker.shipment.dto.response.ShipmentResponse;
import com.example.shipment_tracker.shipment.dto.response.StatusUpdateMessage;
import com.example.shipment_tracker.shipment.mapper.ShipmentMapper;
import com.example.shipment_tracker.shipment.model.Shipment;
import com.example.shipment_tracker.shipment.model.ShipmentStatus;
import com.example.shipment_tracker.shipment.repository.ShipmentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceImplTest {

    @Mock
    private ShipmentRepository shipmentRepository;
    @Mock
    private ShipmentMapper shipmentMapper;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ShipmentServiceImpl service;

    // ---------- helpers (ADAPT if Shipment needs more setup) ----------

    private Shipment shipment(Long id, String trackingNumber, ShipmentStatus status) {
        Shipment s = new Shipment();
        s.setId(id);
        s.setTrackingNumber(trackingNumber);
        s.setStatus(status);
        return s;
    }

    private UpdateStatusRequest updateRequest(ShipmentStatus status, String location) {
        UpdateStatusRequest r = new UpdateStatusRequest(); // ADAPT: builder/constructor if no setters
        r.setStatus(status);
        r.setCurrentLocation(location);
        return r;
    }

    // ---------- createShipment ----------

    @Test
    @DisplayName("createShipment generates a tracking number, saves, notifies and returns the DTO")
    void createShipment_success() {
        CreateShipmentRequest request = mock(CreateShipmentRequest.class);
        ShipmentResponse response = mock(ShipmentResponse.class);
        Shipment entity = shipment(null, null, ShipmentStatus.ORDER_PLACED);
        Shipment saved = shipment(1L, "TRK-SAVED", ShipmentStatus.ORDER_PLACED);

        when(shipmentMapper.toEntity(request)).thenReturn(entity);
        when(shipmentRepository.existsByTrackingNumber(anyString())).thenReturn(false);
        when(shipmentRepository.save(entity)).thenReturn(saved);
        when(shipmentMapper.toDto(saved)).thenReturn(response);

        ShipmentResponse result = service.createShipment(request);

        assertThat(result).isSameAs(response);
        assertThat(entity.getTrackingNumber()).matches("TRK-[0-9A-F]{8}");
        verify(messagingTemplate).convertAndSend(eq("/topic/shipments"), any(StatusUpdateMessage.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/shipments"), any(StatusUpdateMessage.class));
    }

    @Test
    @DisplayName("createShipment fails with TRACKING_NUMBER_ALREADY_EXISTS and does not save or notify")
    void createShipment_duplicateTrackingNumber() {
        CreateShipmentRequest request = mock(CreateShipmentRequest.class);
        when(shipmentMapper.toEntity(request)).thenReturn(new Shipment());
        when(shipmentRepository.existsByTrackingNumber(anyString())).thenReturn(true);

        assertThatThrownBy(() -> service.createShipment(request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.TRACKING_NUMBER_ALREADY_EXISTS);

        verify(shipmentRepository, never()).save(any());
        verifyNoInteractions(messagingTemplate);
    }

    // ---------- reads ----------

    @Test
    void getAllShipments_mapsEveryEntity() {
        Shipment a = shipment(1L, "TRK-A", ShipmentStatus.PROCESSING);
        Shipment b = shipment(2L, "TRK-B", ShipmentStatus.DELIVERED);
        ShipmentResponse ra = mock(ShipmentResponse.class);
        ShipmentResponse rb = mock(ShipmentResponse.class);
        when(shipmentRepository.findAll()).thenReturn(List.of(a, b));
        when(shipmentMapper.toDto(a)).thenReturn(ra);
        when(shipmentMapper.toDto(b)).thenReturn(rb);

        assertThat(service.getAllShipments()).containsExactly(ra, rb);
    }

    @Test
    void getAllShipments_returnsEmptyList() {
        when(shipmentRepository.findAll()).thenReturn(List.of());

        assertThat(service.getAllShipments()).isEmpty();
    }

    @Test
    void getShipmentById_found() {
        Shipment s = shipment(1L, "TRK-A", ShipmentStatus.PROCESSING);
        ShipmentResponse r = mock(ShipmentResponse.class);
        when(shipmentRepository.findById(1L)).thenReturn(Optional.of(s));
        when(shipmentMapper.toDto(s)).thenReturn(r);

        assertThat(service.getShipmentById(1L)).isSameAs(r);
    }

    @Test
    void getShipmentById_notFound() {
        when(shipmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getShipmentById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Shipment not found with ID: 99");
    }

    @Test
    void getShipmentByTrackingNumber_found() {
        Shipment s = shipment(1L, "TRK-A", ShipmentStatus.PROCESSING);
        ShipmentResponse r = mock(ShipmentResponse.class);
        when(shipmentRepository.findByTrackingNumber("TRK-A")).thenReturn(Optional.of(s));
        when(shipmentMapper.toDto(s)).thenReturn(r);

        assertThat(service.getShipmentByTrackingNumber("TRK-A")).isSameAs(r);
    }

    @Test
    void getShipmentByTrackingNumber_notFound() {
        when(shipmentRepository.findByTrackingNumber("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getShipmentByTrackingNumber("NOPE"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Shipment not found with tracking number: NOPE");
    }

    // ---------- updateShipmentStatus ----------

    @Test
    @DisplayName("updateShipmentStatus updates status and location and broadcasts to both topics")
    void updateShipmentStatus_withLocation() {
        Shipment s = shipment(5L, "TRK-5", ShipmentStatus.PROCESSING);
        ShipmentResponse r = mock(ShipmentResponse.class);
        when(shipmentRepository.findById(5L)).thenReturn(Optional.of(s));
        when(shipmentRepository.save(s)).thenReturn(s);
        when(shipmentMapper.toDto(s)).thenReturn(r);

        ShipmentResponse result = service.updateShipmentStatus(
                updateRequest(ShipmentStatus.IN_TRANSIT, "Tunis"), 5L);

        assertThat(result).isSameAs(r);
        assertThat(s.getStatus()).isEqualTo(ShipmentStatus.IN_TRANSIT);
        assertThat(s.getCurrentLocation()).isEqualTo("Tunis");

        ArgumentCaptor<StatusUpdateMessage> captor = ArgumentCaptor.forClass(StatusUpdateMessage.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/shipments"), captor.capture());
        verify(messagingTemplate).convertAndSend(eq("/topic/shipments"), any(StatusUpdateMessage.class));

        StatusUpdateMessage message = captor.getValue();
        assertThat(message.getShipmentId()).isEqualTo(5L);
        assertThat(message.getTrackingNumber()).isEqualTo("TRK-5");
        assertThat(message.getStatus()).isEqualTo(ShipmentStatus.IN_TRANSIT);
        assertThat(message.getMessage()).isEqualTo("Package is in transit");
    }

    @Test
    @DisplayName("updateShipmentStatus keeps the current location when the request has none")
    void updateShipmentStatus_withoutLocation_keepsExistingLocation() {
        Shipment s = shipment(5L, "TRK-5", ShipmentStatus.PROCESSING);
        s.setCurrentLocation("Sfax");
        when(shipmentRepository.findById(5L)).thenReturn(Optional.of(s));
        when(shipmentRepository.save(s)).thenReturn(s);

        service.updateShipmentStatus(updateRequest(ShipmentStatus.PICKED_UP, null), 5L);

        assertThat(s.getCurrentLocation()).isEqualTo("Sfax");
        assertThat(s.getStatus()).isEqualTo(ShipmentStatus.PICKED_UP);
    }

    @Test
    void updateShipmentStatus_notFound_neverSavesOrNotifies() {
        when(shipmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.updateShipmentStatus(updateRequest(ShipmentStatus.DELIVERED, null), 99L))
                .isInstanceOf(EntityNotFoundException.class);

        verify(shipmentRepository, never()).save(any());
        verifyNoInteractions(messagingTemplate);
    }

    @ParameterizedTest(name = "{0} -> \"{1}\"")
    @CsvSource({
            "ORDER_PLACED,Order has been placed",
            "PROCESSING,Order is being processed",
            "PICKED_UP,Package has been picked up",
            "IN_TRANSIT,Package is in transit",
            "OUT_FOR_DELIVERY,Package is out for delivery",
            "DELIVERED,Package has been delivered",
            "EXCEPTION,Delivery exception occurred"
    })
    void statusMessage_isMappedForEveryStatus(ShipmentStatus status, String expectedMessage) {
        Shipment s = shipment(1L, "TRK-1", ShipmentStatus.ORDER_PLACED);
        when(shipmentRepository.findById(1L)).thenReturn(Optional.of(s));
        when(shipmentRepository.save(s)).thenReturn(s);

        service.updateShipmentStatus(updateRequest(status, null), 1L);

        ArgumentCaptor<StatusUpdateMessage> captor = ArgumentCaptor.forClass(StatusUpdateMessage.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/shipments"), captor.capture());
        assertThat(captor.getValue().getMessage()).isEqualTo(expectedMessage);
    }

    // ---------- deleteShipment ----------

    @Test
    void deleteShipment_found() {
        Shipment s = shipment(1L, "TRK-1", ShipmentStatus.DELIVERED);
        when(shipmentRepository.findById(1L)).thenReturn(Optional.of(s));

        service.deleteShipment(1L);

        verify(shipmentRepository).delete(s);
    }

    @Test
    void deleteShipment_notFound() {
        when(shipmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteShipment(99L))
                .isInstanceOf(EntityNotFoundException.class);

        verify(shipmentRepository, never()).delete(any());
    }


    @Test
    @DisplayName("update path: a tracking number used by no other shipment is accepted")
    void validateUniqueFields_update_noConflict() {
        when(shipmentRepository.existsByTrackingNumberAndIdNot("TRK-1", 5L)).thenReturn(false);

        assertThatCode(() ->
                ReflectionTestUtils.invokeMethod(service, "validateUniqueFields", "TRK-1", 5L))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("update path: a tracking number used by another shipment is rejected")
    void validateUniqueFields_update_conflict() {
        when(shipmentRepository.existsByTrackingNumberAndIdNot("TRK-1", 5L)).thenReturn(true);

        assertThatThrownBy(() ->
                ReflectionTestUtils.invokeMethod(service, "validateUniqueFields", "TRK-1", 5L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.TRACKING_NUMBER_ALREADY_EXISTS);
    }
}