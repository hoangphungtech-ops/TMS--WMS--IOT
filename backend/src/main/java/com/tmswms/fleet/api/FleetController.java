package com.tmswms.fleet.api;

import com.tmswms.fleet.api.FleetDtos.*;
import com.tmswms.fleet.application.FleetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class FleetController {

    private final FleetService fleetService;

    public FleetController(FleetService fleetService) {
        this.fleetService = fleetService;
    }

    @GetMapping("/vehicles")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','IOT_VIEWER','DRIVER')")
    public List<VehicleResponse> listVehicles() {
        return fleetService.listVehicles();
    }

    @GetMapping("/vehicles/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','IOT_VIEWER','DRIVER')")
    public VehicleResponse getVehicle(@PathVariable Long id) {
        return fleetService.getVehicle(id);
    }

    @PostMapping("/vehicles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public VehicleResponse createVehicle(@Valid @RequestBody CreateVehicleRequest req) {
        return fleetService.createVehicle(req);
    }

    @PatchMapping("/vehicles/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public VehicleResponse updateVehicleStatus(@PathVariable Long id, @Valid @RequestBody UpdateVehicleStatusRequest req) {
        return fleetService.updateVehicleStatus(id, req.status());
    }

    @GetMapping("/drivers")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','DRIVER')")
    public List<DriverResponse> listDrivers() {
        return fleetService.listDrivers();
    }

    @GetMapping("/drivers/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','WAREHOUSE_MANAGER','DRIVER')")
    public DriverResponse getDriver(@PathVariable Long id) {
        return fleetService.getDriver(id);
    }

    @PostMapping("/drivers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public DriverResponse createDriver(@Valid @RequestBody CreateDriverRequest req) {
        return fleetService.createDriver(req);
    }

    @PatchMapping("/drivers/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public DriverResponse updateDriverStatus(@PathVariable Long id, @Valid @RequestBody UpdateDriverStatusRequest req) {
        return fleetService.updateDriverStatus(id, req.status());
    }
}
