package com.tmswms.tracking.application;

import com.tmswms.common.exception.ApiException;
import com.tmswms.fleet.domain.Vehicle;
import com.tmswms.tracking.api.TrackingDtos.*;
import com.tmswms.tracking.domain.Geofence;
import com.tmswms.tracking.domain.GpsTelemetry;
import com.tmswms.tracking.infrastructure.GeofenceRepository;
import com.tmswms.tracking.infrastructure.GpsTelemetryRepository;
import com.tmswms.transport.domain.Trip;
import com.tmswms.warehouse.application.WarehouseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class TrackingService {

    private final GpsTelemetryRepository telemetryRepository;
    private final GeofenceRepository geofenceRepository;
    private final WarehouseService warehouseService;

    public TrackingService(
            GpsTelemetryRepository telemetryRepository,
            GeofenceRepository geofenceRepository,
            WarehouseService warehouseService
    ) {
        this.telemetryRepository = telemetryRepository;
        this.geofenceRepository = geofenceRepository;
        this.warehouseService = warehouseService;
    }

    @Transactional(readOnly = true)
    public List<TelemetryPointResponse> latestVehiclePositions() {
        return telemetryRepository.findLatestPerVehicle().stream()
                .map(TelemetryPointResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TelemetryPointResponse> vehicleHistory(Long vehicleId, Instant from, Instant to) {
        Instant start = from != null ? from : Instant.now().minusSeconds(86400);
        Instant end = to != null ? to : Instant.now();
        return telemetryRepository.findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(vehicleId, start, end)
                .stream().map(TelemetryPointResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TelemetryPointResponse> tripRoute(Long tripId) {
        return telemetryRepository.findByTripIdOrderByRecordedAtAsc(tripId)
                .stream().map(TelemetryPointResponse::from).toList();
    }

    @Transactional
    public Optional<GpsTelemetry> recordTelemetryIfNew(
            String deviceId, String messageId, Vehicle vehicle, Trip trip,
            BigDecimal lat, BigDecimal lng, BigDecimal speedKmh, BigDecimal heading,
            BigDecimal altitudeM, BigDecimal accuracyM, Integer batteryPct, Instant recordedAt
    ) {
        if (telemetryRepository.findByDeviceIdAndMessageId(deviceId, messageId).isPresent()) {
            return Optional.empty();
        }
        GpsTelemetry t = new GpsTelemetry();
        t.setDeviceId(deviceId);
        t.setMessageId(messageId);
        t.setVehicle(vehicle);
        t.setTrip(trip);
        t.setLatitude(lat);
        t.setLongitude(lng);
        t.setSpeedKmh(speedKmh != null ? speedKmh : BigDecimal.ZERO);
        t.setHeading(heading);
        t.setAltitudeM(altitudeM);
        t.setAccuracyM(accuracyM);
        t.setBatteryPct(batteryPct);
        t.setRecordedAt(recordedAt != null ? recordedAt : Instant.now());
        t.setReceivedAt(Instant.now());
        return Optional.of(telemetryRepository.save(t));
    }

    @Transactional(readOnly = true)
    public List<GeofenceResponse> listGeofences() {
        return geofenceRepository.findAll().stream().map(GeofenceResponse::from).toList();
    }

    @Transactional
    public GeofenceResponse createGeofence(CreateGeofenceRequest req) {
        String code = req.code().trim().toUpperCase();
        if (geofenceRepository.existsByCode(code)) {
            throw ApiException.conflict("Geofence code already exists: " + code);
        }
        Geofence g = new Geofence();
        g.setCode(code);
        g.setName(req.name().trim());
        if (req.warehouseId() != null) {
            g.setWarehouse(warehouseService.findWarehouseEntity(req.warehouseId()));
        }
        g.setCenterLat(req.centerLat());
        g.setCenterLng(req.centerLng());
        g.setRadiusMeters(req.radiusMeters());
        return GeofenceResponse.from(geofenceRepository.save(g));
    }

    @Transactional(readOnly = true)
    public Optional<GpsTelemetry> previousPoint(String deviceId, Long currentId) {
        return telemetryRepository.findFirstByDeviceIdAndIdLessThanOrderByIdDesc(deviceId, currentId);
    }

    @Transactional(readOnly = true)
    public List<Geofence> activeGeofences() {
        return geofenceRepository.findByActiveTrue();
    }

    public static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double R = 6_371_000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
