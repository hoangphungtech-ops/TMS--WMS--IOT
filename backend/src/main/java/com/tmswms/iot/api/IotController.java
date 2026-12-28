package com.tmswms.iot.api;

import com.tmswms.common.api.PageResponse;
import com.tmswms.iot.api.IotDtos.*;
import com.tmswms.iot.application.IotService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class IotController {

    private final IotService iotService;

    public IotController(IotService iotService) {
        this.iotService = iotService;
    }

    @GetMapping("/iot/devices")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','DISPATCHER','IOT_VIEWER')")
    public List<DeviceResponse> listDevices() {
        return iotService.listDevices();
    }

    @PostMapping("/iot/devices")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public DeviceResponse registerDevice(@Valid @RequestBody RegisterDeviceRequest req) {
        return iotService.registerDevice(req);
    }

    @PatchMapping("/iot/devices/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public DeviceResponse updateDeviceStatus(@PathVariable Long id, @Valid @RequestBody UpdateDeviceStatusRequest req) {
        return iotService.updateDeviceStatus(id, req.status());
    }

    @GetMapping("/iot/rfid-scans")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','IOT_VIEWER')")
    public PageResponse<RfidScanResponse> listRfidScans(
            @RequestParam(required = false) String rfidTag,
            @PageableDefault(size = 25, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return iotService.listRfidScans(rfidTag, pageable);
    }

    @PostMapping("/iot/rfid-scans/ingest")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public IngestResult ingestRfid(@Valid @RequestBody RfidIngestRequest req) {
        return iotService.ingestRfid(req);
    }

    @PostMapping("/iot/gps/ingest")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    public IngestResult ingestGps(@Valid @RequestBody GpsIngestRequest req) {
        return iotService.ingestGps(req);
    }

    @GetMapping("/iot/temperature")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public PageResponse<TemperatureTelemetryResponse> listTemperature(
            @RequestParam(required = false) String deviceId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(size = 25, sort = "recordedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return iotService.listTemperatureReadings(deviceId, from, to, pageable);
    }

    @GetMapping("/iot/temperature/latest")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public List<TemperatureTelemetryResponse> latestTemperature() {
        return iotService.latestTemperaturePerDevice();
    }

    @GetMapping("/iot/temperature/thresholds")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public TemperatureThresholdResponse temperatureThresholds() {
        return iotService.getTemperatureThresholds();
    }

    @PostMapping("/iot/temperature/ingest")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public IngestResult ingestTemperature(@Valid @RequestBody TemperatureIngestRequest req) {
        return iotService.ingestTemperature(req);
    }

    @PostMapping("/iot/devices/heartbeat")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','DISPATCHER')")
    public void heartbeat(@Valid @RequestBody DeviceHeartbeatRequest req) {
        iotService.handleHeartbeat(req);
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','DISPATCHER','IOT_VIEWER')")
    public PageResponse<AlertResponse> listAlerts(
            @RequestParam(required = false) Boolean acknowledged,
            @PageableDefault(size = 25, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return iotService.listAlerts(acknowledged, pageable);
    }

    @PostMapping("/alerts/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','DISPATCHER')")
    public AlertResponse acknowledgeAlert(@PathVariable Long id) {
        return iotService.acknowledgeAlert(id);
    }

    @PostMapping("/alerts/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','DISPATCHER')")
    public AlertResponse resolveAlert(@PathVariable Long id) {
        return iotService.resolveAlert(id);
    }
}
