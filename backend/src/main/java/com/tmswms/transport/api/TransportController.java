package com.tmswms.transport.api;

import com.tmswms.common.api.PageResponse;
import com.tmswms.transport.api.TransportDtos.*;
import com.tmswms.transport.application.TransportService;
import com.tmswms.transport.domain.TransportEnums.ShipmentStatus;
import com.tmswms.transport.domain.TransportEnums.TripStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class TransportController {

    private final TransportService transportService;

    public TransportController(TransportService transportService) {
        this.transportService = transportService;
    }

    @GetMapping("/shipments")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','DRIVER','IOT_VIEWER')")
    public PageResponse<ShipmentResponse> listShipments(
            @RequestParam(required = false) ShipmentStatus status,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return transportService.listShipments(status, pageable);
    }

    @GetMapping("/shipments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','DRIVER','IOT_VIEWER')")
    public ShipmentResponse getShipment(@PathVariable Long id) {
        return transportService.getShipment(id);
    }

    @PostMapping("/shipments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER')")
    public ShipmentResponse createShipment(@Valid @RequestBody CreateShipmentRequest req) {
        return transportService.createShipment(req);
    }

    @PatchMapping("/shipments/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    public ShipmentResponse updateShipmentStatus(@PathVariable Long id, @Valid @RequestBody UpdateShipmentStatusRequest req) {
        return transportService.updateShipmentStatus(id, req.status(), req.notes());
    }

    @PostMapping("/shipments/{id}/pod")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    public PodResponse recordPod(@PathVariable Long id, @Valid @RequestBody CreatePodRequest req) {
        return transportService.recordPod(id, req);
    }

    @GetMapping("/shipments/{id}/pod")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','DRIVER')")
    public PodResponse getPod(@PathVariable Long id) {
        return transportService.getPod(id);
    }

    @GetMapping("/trips")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','DRIVER','IOT_VIEWER')")
    public PageResponse<TripResponse> listTrips(
            @RequestParam(required = false) TripStatus status,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return transportService.listTrips(status, pageable);
    }

    @GetMapping("/trips/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','DRIVER','IOT_VIEWER')")
    public TripResponse getTrip(@PathVariable Long id) {
        return transportService.getTrip(id);
    }

    @PostMapping("/trips")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public TripResponse createTrip(@Valid @RequestBody CreateTripRequest req) {
        return transportService.createTrip(req);
    }

    @PostMapping("/trips/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public TripResponse assignTrip(@PathVariable Long id, @Valid @RequestBody AssignTripRequest req) {
        return transportService.assignTrip(id, req);
    }

    @PostMapping("/trips/{id}/stops")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public TripResponse addStop(@PathVariable Long id, @Valid @RequestBody AddTripStopRequest req) {
        return transportService.addStop(id, req);
    }

    @PostMapping("/trips/{id}/dispatch")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public TripResponse dispatchTrip(@PathVariable Long id) {
        return transportService.dispatchTrip(id);
    }

    @PostMapping("/trips/{id}/start")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    public TripResponse startTrip(@PathVariable Long id) {
        return transportService.startTrip(id);
    }

    @PostMapping("/trips/{id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    public TripResponse completeTrip(@PathVariable Long id) {
        return transportService.completeTrip(id);
    }

    @PostMapping("/trips/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public TripResponse cancelTrip(@PathVariable Long id) {
        return transportService.cancelTrip(id);
    }

    @PatchMapping("/trip-stops/{stopId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    public TripStopResponse updateStopStatus(@PathVariable Long stopId, @Valid @RequestBody UpdateStopStatusRequest req) {
        return transportService.updateStopStatus(stopId, req.status());
    }
}
