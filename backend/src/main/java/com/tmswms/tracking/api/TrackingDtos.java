package com.tmswms.tracking.api;

import com.tmswms.tracking.domain.Geofence;
import com.tmswms.tracking.domain.GpsTelemetry;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class TrackingDtos {
    private TrackingDtos() {}

    public record TelemetryPointResponse(
            Long id, String deviceId, String messageId, Long vehicleId, String vehiclePlate,
            Long tripId, String tripCode, BigDecimal latitude, BigDecimal longitude,
            BigDecimal speedKmh, BigDecimal heading, BigDecimal altitudeM,
            BigDecimal accuracyM, Integer batteryPct, Instant recordedAt
    ) {
        public static TelemetryPointResponse from(GpsTelemetry g) {
            return new TelemetryPointResponse(
                    g.getId(), g.getDeviceId(), g.getMessageId(),
                    g.getVehicle() != null ? g.getVehicle().getId() : null,
                    g.getVehicle() != null ? g.getVehicle().getPlateNumber() : null,
                    g.getTrip() != null ? g.getTrip().getId() : null,
                    g.getTrip() != null ? g.getTrip().getTripCode() : null,
                    g.getLatitude(), g.getLongitude(), g.getSpeedKmh(), g.getHeading(),
                    g.getAltitudeM(), g.getAccuracyM(), g.getBatteryPct(), g.getRecordedAt()
            );
        }
    }

    public record CreateGeofenceRequest(
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 120) String name,
            Long warehouseId,
            @NotNull BigDecimal centerLat,
            @NotNull BigDecimal centerLng,
            @NotNull @DecimalMin("1.0") BigDecimal radiusMeters
    ) {}

    public record GeofenceResponse(
            Long id, String code, String name, Long warehouseId,
            BigDecimal centerLat, BigDecimal centerLng, BigDecimal radiusMeters, boolean active
    ) {
        public static GeofenceResponse from(Geofence g) {
            return new GeofenceResponse(
                    g.getId(), g.getCode(), g.getName(),
                    g.getWarehouse() != null ? g.getWarehouse().getId() : null,
                    g.getCenterLat(), g.getCenterLng(), g.getRadiusMeters(), g.isActive()
            );
        }
    }
}
