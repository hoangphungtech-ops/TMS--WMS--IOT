package com.tmswms.transport.api;

import com.tmswms.transport.domain.DeliveryProof;
import com.tmswms.transport.domain.Shipment;
import com.tmswms.transport.domain.TransportEnums.*;
import com.tmswms.transport.domain.Trip;
import com.tmswms.transport.domain.TripStop;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class TransportDtos {
    private TransportDtos() {}

    public record CreateShipmentRequest(
            Long warehouseOrderId,
            Long originWarehouseId,
            @NotBlank @Size(max = 255) String originAddress,
            @NotBlank @Size(max = 150) String destinationName,
            @NotBlank @Size(max = 255) String destinationAddress,
            BigDecimal destinationLat,
            BigDecimal destinationLng,
            @DecimalMin("0.0") BigDecimal cargoWeightKg,
            @DecimalMin("0.0") BigDecimal cargoVolumeM3,
            Priority priority,
            Instant requestedDeliveryAt,
            @Size(max = 500) String notes
    ) {}

    public record UpdateShipmentStatusRequest(@NotNull ShipmentStatus status, String notes) {}

    public record ShipmentResponse(
            Long id, String shipmentCode, Long warehouseOrderId, Long originWarehouseId,
            String originAddress, String destinationName, String destinationAddress,
            BigDecimal destinationLat, BigDecimal destinationLng,
            BigDecimal cargoWeightKg, BigDecimal cargoVolumeM3, Priority priority,
            ShipmentStatus status, Instant requestedDeliveryAt, Instant deliveredAt, String notes
    ) {
        public static ShipmentResponse from(Shipment s) {
            return new ShipmentResponse(
                    s.getId(), s.getShipmentCode(),
                    s.getWarehouseOrder() != null ? s.getWarehouseOrder().getId() : null,
                    s.getOriginWarehouse() != null ? s.getOriginWarehouse().getId() : null,
                    s.getOriginAddress(), s.getDestinationName(), s.getDestinationAddress(),
                    s.getDestinationLat(), s.getDestinationLng(),
                    s.getCargoWeightKg(), s.getCargoVolumeM3(), s.getPriority(),
                    s.getStatus(), s.getRequestedDeliveryAt(), s.getDeliveredAt(), s.getNotes()
            );
        }
    }

    public record CreateTripRequest(
            Long vehicleId,
            Long driverId,
            Instant plannedDepartureAt,
            Instant plannedArrivalAt,
            BigDecimal totalDistanceKm,
            String routePolyline,
            @Size(max = 500) String notes
    ) {}

    public record AssignTripRequest(@NotNull Long vehicleId, @NotNull Long driverId) {}

    public record AddTripStopRequest(
            @NotNull Long shipmentId,
            int stopSequence,
            @NotNull StopType stopType,
            @NotBlank @Size(max = 255) String address,
            BigDecimal latitude,
            BigDecimal longitude,
            Instant plannedAt
    ) {}

    public record UpdateStopStatusRequest(@NotNull StopStatus status) {}

    public record TripStopResponse(
            Long id, Long shipmentId, String shipmentCode, int stopSequence,
            StopType stopType, String address, BigDecimal latitude, BigDecimal longitude,
            Instant plannedAt, Instant arrivedAt, Instant completedAt, StopStatus status
    ) {
        public static TripStopResponse from(TripStop st) {
            return new TripStopResponse(
                    st.getId(), st.getShipment().getId(), st.getShipment().getShipmentCode(),
                    st.getStopSequence(), st.getStopType(), st.getAddress(),
                    st.getLatitude(), st.getLongitude(), st.getPlannedAt(),
                    st.getArrivedAt(), st.getCompletedAt(), st.getStatus()
            );
        }
    }

    public record TripResponse(
            Long id, String tripCode, Long vehicleId, String vehiclePlate,
            Long driverId, String driverName, TripStatus status,
            Instant plannedDepartureAt, Instant actualDepartureAt,
            Instant plannedArrivalAt, Instant actualArrivalAt,
            BigDecimal totalDistanceKm, String routePolyline, String notes,
            List<TripStopResponse> stops
    ) {
        public static TripResponse from(Trip t) {
            return new TripResponse(
                    t.getId(), t.getTripCode(),
                    t.getVehicle() != null ? t.getVehicle().getId() : null,
                    t.getVehicle() != null ? t.getVehicle().getPlateNumber() : null,
                    t.getDriver() != null ? t.getDriver().getId() : null,
                    t.getDriver() != null ? t.getDriver().getFullName() : null,
                    t.getStatus(), t.getPlannedDepartureAt(), t.getActualDepartureAt(),
                    t.getPlannedArrivalAt(), t.getActualArrivalAt(),
                    t.getTotalDistanceKm(), t.getRoutePolyline(), t.getNotes(),
                    t.getStops().stream().map(TripStopResponse::from).toList()
            );
        }
    }

    public record CreatePodRequest(
            Long tripId,
            @NotBlank @Size(max = 120) String recipientName,
            @Size(max = 30) String recipientPhone,
            @Size(max = 255) String signatureRef,
            @Size(max = 255) String photoRef,
            @Size(max = 500) String notes,
            Instant deliveredAt
    ) {}

    public record PodResponse(
            Long id, Long shipmentId, String shipmentCode, Long tripId,
            String recipientName, String recipientPhone, String signatureRef,
            String photoRef, String notes, Instant deliveredAt
    ) {
        public static PodResponse from(DeliveryProof p) {
            return new PodResponse(
                    p.getId(), p.getShipment().getId(), p.getShipment().getShipmentCode(),
                    p.getTrip() != null ? p.getTrip().getId() : null,
                    p.getRecipientName(), p.getRecipientPhone(), p.getSignatureRef(),
                    p.getPhotoRef(), p.getNotes(), p.getDeliveredAt()
            );
        }
    }
}
