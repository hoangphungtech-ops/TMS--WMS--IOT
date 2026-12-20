package com.tmswms.tracking.api;

import com.tmswms.tracking.api.TrackingDtos.*;
import com.tmswms.tracking.application.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @GetMapping("/tracking/vehicles/latest")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','IOT_VIEWER','DRIVER')")
    public List<TelemetryPointResponse> latestVehiclePositions() {
        return trackingService.latestVehiclePositions();
    }

    @GetMapping("/tracking/vehicles/{vehicleId}/history")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','IOT_VIEWER')")
    public List<TelemetryPointResponse> vehicleHistory(
            @PathVariable Long vehicleId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to
    ) {
        return trackingService.vehicleHistory(vehicleId, from, to);
    }

    @GetMapping("/tracking/trips/{tripId}/route")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','IOT_VIEWER','DRIVER')")
    public List<TelemetryPointResponse> tripRoute(@PathVariable Long tripId) {
        return trackingService.tripRoute(tripId);
    }

    @GetMapping("/geofences")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','IOT_VIEWER')")
    public List<GeofenceResponse> listGeofences() {
        return trackingService.listGeofences();
    }

    @PostMapping("/geofences")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER')")
    public GeofenceResponse createGeofence(@Valid @RequestBody CreateGeofenceRequest req) {
        return trackingService.createGeofence(req);
    }
}
