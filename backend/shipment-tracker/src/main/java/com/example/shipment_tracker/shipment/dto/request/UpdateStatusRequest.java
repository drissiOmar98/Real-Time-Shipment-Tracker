package com.example.shipment_tracker.shipment.dto.request;

import com.example.shipment_tracker.shipment.model.ShipmentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStatusRequest {
    @NotNull(message = "Status is required")
    private ShipmentStatus status;
    private String currentLocation;
}
