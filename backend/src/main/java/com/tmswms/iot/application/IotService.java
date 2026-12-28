package com.tmswms.iot.application;

import tools.jackson.databind.ObjectMapper;
import com.tmswms.common.api.PageResponse;
import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.exception.ApiException;
import com.tmswms.common.util.CodeGenerator;
import com.tmswms.common.util.SecurityUtils;
import com.tmswms.config.IotProperties;
import com.tmswms.fleet.application.FleetService;
import com.tmswms.fleet.domain.Vehicle;
import com.tmswms.identity.application.IdentityService;
import com.tmswms.inventory.application.InventoryService;
import com.tmswms.inventory.domain.Product;
import com.tmswms.iot.api.IotDtos.*;
import com.tmswms.iot.domain.IotAlert;
import com.tmswms.iot.domain.IotDevice;
import com.tmswms.iot.domain.IotEnums.*;
import com.tmswms.iot.domain.RfidScanEvent;
import com.tmswms.iot.infrastructure.IotAlertRepository;
import com.tmswms.iot.infrastructure.IotDeviceRepository;
import com.tmswms.iot.infrastructure.RfidScanEventRepository;
import com.tmswms.tracking.api.TrackingDtos.TelemetryPointResponse;
import com.tmswms.tracking.application.TrackingService;
import com.tmswms.tracking.domain.Geofence;
import com.tmswms.tracking.domain.GpsTelemetry;
import com.tmswms.transport.application.TransportService;
import com.tmswms.transport.domain.Trip;
import com.tmswms.warehouse.application.WarehouseService;
import com.tmswms.warehouse.domain.Warehouse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class IotService {

    private static final Logger log = LoggerFactory.getLogger(IotService.class);

    private final IotDeviceRepository deviceRepository;
    private final RfidScanEventRepository rfidRepository;
    private final IotAlertRepository alertRepository;
    private final WarehouseService warehouseService;
    private final InventoryService inventoryService;
    private final FleetService fleetService;
    private final TransportService transportService;
    private final TrackingService trackingService;
    private final IdentityService identityService;
    private final IotProperties iotProperties;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher events;

    public IotService(
            IotDeviceRepository deviceRepository,
            RfidScanEventRepository rfidRepository,
            IotAlertRepository alertRepository,
            WarehouseService warehouseService,
            InventoryService inventoryService,
            FleetService fleetService,
            TransportService transportService,
            TrackingService trackingService,
            IdentityService identityService,
            IotProperties iotProperties,
            SimpMessagingTemplate messagingTemplate,
            ObjectMapper objectMapper,
            ApplicationEventPublisher events
    ) {
        this.deviceRepository = deviceRepository;
        this.rfidRepository = rfidRepository;
        this.alertRepository = alertRepository;
        this.warehouseService = warehouseService;
        this.inventoryService = inventoryService;
        this.fleetService = fleetService;
        this.transportService = transportService;
        this.trackingService = trackingService;
        this.identityService = identityService;
        this.iotProperties = iotProperties;
        this.messagingTemplate = messagingTemplate;
        this.objectMapper = objectMapper;
        this.events = events;
    }

    // ---- Devices ----
    @Transactional(readOnly = true)
    public List<DeviceResponse> listDevices() {
        return deviceRepository.findAll().stream().map(DeviceResponse::from).toList();
    }

    @Transactional
    public DeviceResponse registerDevice(RegisterDeviceRequest req) {
        String devId = req.deviceId().trim();
        if (deviceRepository.existsByDeviceId(devId)) {
            throw ApiException.conflict("Device already exists: " + devId);
        }
        IotDevice d = new IotDevice();
        d.setDeviceId(devId);
        d.setDeviceType(req.deviceType());
        d.setName(req.name().trim());
        d.setSiteCode(req.siteCode().trim().toUpperCase());
        if (req.warehouseId() != null) d.setWarehouse(warehouseService.findWarehouseEntity(req.warehouseId()));
        if (req.vehicleId() != null) d.setVehicle(fleetService.findVehicleEntity(req.vehicleId()));
        d.setFirmwareVersion(req.firmwareVersion());
        d.setStatus(DeviceStatus.OFFLINE);
        IotDevice saved = deviceRepository.save(d);
        events.publishEvent(AuditEvent.of("iot", "REGISTER_DEVICE", "IotDevice",
                String.valueOf(saved.getId()), "{\"deviceId\":\"" + devId + "\"}"));
        return DeviceResponse.from(saved);
    }

    @Transactional
    public DeviceResponse updateDeviceStatus(Long id, DeviceStatus status) {
        IotDevice d = deviceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Device not found: " + id));
        d.setStatus(status);
        return DeviceResponse.from(deviceRepository.save(d));
    }

    // ---- RFID Ingestion (Idempotent) ----
    @Transactional
    public IngestResult ingestRfid(RfidIngestRequest req) {
        String deviceId = req.deviceId().trim();
        String messageId = req.messageId().trim();
        if (rfidRepository.findByDeviceIdAndMessageId(deviceId, messageId).isPresent()) {
            return new IngestResult("DUPLICATE", messageId, "RFID scan already ingested");
        }

        IotDevice device = deviceRepository.findByDeviceId(deviceId).orElse(null);
        Warehouse wh = device != null ? device.getWarehouse() : null;
        if (device != null) {
            device.setStatus(DeviceStatus.ONLINE);
            device.setLastHeartbeatAt(Instant.now());
            deviceRepository.save(device);
        }

        Optional<Product> matchedProduct = inventoryService.findProductByRfidTag(req.rfidTag().trim());
        RfidScanEvent ev = new RfidScanEvent();
        ev.setDeviceId(deviceId);
        ev.setMessageId(messageId);
        ev.setRfidTag(req.rfidTag().trim());
        ev.setWarehouse(wh);
        ev.setZoneCode(req.zoneCode());
        ev.setBinCode(req.binCode());
        ev.setDirection(req.direction() != null ? req.direction() : ScanDirection.CHECK);
        ev.setRssi(req.rssi());
        ev.setEventTime(req.eventTime() != null ? req.eventTime() : Instant.now());
        ev.setReceivedAt(Instant.now());
        ev.setProcessingStatus(matchedProduct.isPresent() ? ScanProcessingStatus.PROCESSED : ScanProcessingStatus.UNMATCHED);
        try {
            ev.setRawPayload(objectMapper.writeValueAsString(req));
        } catch (Exception ignored) {}

        RfidScanEvent saved = rfidRepository.save(ev);
        messagingTemplate.convertAndSend("/topic/iot/rfid", RfidScanResponse.from(saved));

        if (matchedProduct.isEmpty()) {
            raiseAlert(deviceId, null, wh, AlertType.UNMATCHED_RFID, AlertSeverity.WARNING,
                    "Unmatched RFID tag scanned",
                    "Tag " + req.rfidTag() + " scanned by " + deviceId + " does not match any SKU.");
            return new IngestResult("UNMATCHED", messageId, "RFID tag not mapped to any product");
        }
        return new IngestResult("PROCESSED", messageId, "Matched SKU " + matchedProduct.get().getSku());
    }

    // ---- GPS Ingestion (Idempotent + Overspeed + Geofence) ----
    @Transactional
    public IngestResult ingestGps(GpsIngestRequest req) {
        String deviceId = req.deviceId().trim();
        String messageId = req.messageId().trim();

        IotDevice device = deviceRepository.findByDeviceId(deviceId).orElse(null);
        Vehicle vehicle = device != null ? device.getVehicle() : null;
        if (vehicle == null && req.vehiclePlate() != null && !req.vehiclePlate().isBlank()) {
            vehicle = fleetService.findVehicleByPlate(req.vehiclePlate()).orElse(null);
        }
        Trip activeTrip = vehicle != null
                ? transportService.findActiveTripForVehicle(vehicle.getId()).orElse(null)
                : null;

        if (device != null) {
            device.setStatus(DeviceStatus.ONLINE);
            device.setLastHeartbeatAt(Instant.now());
            deviceRepository.save(device);
        }

        Optional<GpsTelemetry> savedOpt = trackingService.recordTelemetryIfNew(
                deviceId, messageId, vehicle, activeTrip,
                req.latitude(), req.longitude(), req.speedKmh(), req.heading(),
                req.altitudeM(), req.accuracyM(), req.batteryPct(), req.recordedAt()
        );
        if (savedOpt.isEmpty()) {
            return new IngestResult("DUPLICATE", messageId, "GPS telemetry already ingested");
        }

        GpsTelemetry saved = savedOpt.get();
        messagingTemplate.convertAndSend("/topic/tracking/gps", TelemetryPointResponse.from(saved));

        // Overspeed rule
        if (saved.getSpeedKmh() != null && saved.getSpeedKmh().doubleValue() > iotProperties.overspeedKmh()) {
            raiseAlert(deviceId, vehicle, null, AlertType.OVERSPEED, AlertSeverity.CRITICAL,
                    "Overspeed detected",
                    "Device " + deviceId + " reported " + saved.getSpeedKmh() + " km/h (limit " + iotProperties.overspeedKmh() + ")");
        }

        // Geofence exit: alert only on inside -> outside
        GpsTelemetry previous = trackingService.previousPoint(deviceId, saved.getId()).orElse(null);
        if (previous != null) {
            for (Geofence gf : trackingService.activeGeofences()) {
                if (isInside(gf, previous) && !isInside(gf, saved)) {
                    raiseAlert(deviceId, vehicle, null, AlertType.GEOFENCE_BREACH, AlertSeverity.WARNING,
                            "Geofence exit", "Device " + deviceId + " left geofence " + gf.getCode());
                }
            }
        }
        // Geofence distance log (if active geofences exist and vehicle is outside all configured warehouse perimeters)
        for (Geofence gf : trackingService.activeGeofences()) {
            double distance = TrackingService.haversineMeters(
                    gf.getCenterLat().doubleValue(), gf.getCenterLng().doubleValue(),
                    saved.getLatitude().doubleValue(), saved.getLongitude().doubleValue()
            );
            if (distance > gf.getRadiusMeters().doubleValue()) {
                log.debug("Vehicle/device {} is {}m outside geofence {}", deviceId, Math.round(distance), gf.getCode());
            }
        }

        return new IngestResult("PROCESSED", messageId, "GPS telemetry recorded");
    }

    // ---- Heartbeat & LWT ----
    @Transactional
    public void handleHeartbeat(DeviceHeartbeatRequest req) {
        IotDevice device = deviceRepository.findByDeviceId(req.deviceId().trim()).orElse(null);
        if (device == null) {
            log.warn("Heartbeat from unregistered device: {}", req.deviceId());
            return;
        }
        DeviceStatus prev = device.getStatus();
        device.setStatus(req.status());
        device.setLastHeartbeatAt(req.timestamp() != null ? req.timestamp() : Instant.now());
        if (req.firmwareVersion() != null && !req.firmwareVersion().isBlank()) {
            device.setFirmwareVersion(req.firmwareVersion());
        }
        if (req.ipAddress() != null && !req.ipAddress().isBlank()) {
            device.setLastSeenIp(req.ipAddress());
        }
        deviceRepository.save(device);

        if (req.status() == DeviceStatus.OFFLINE && prev != DeviceStatus.OFFLINE) {
            raiseAlert(device.getDeviceId(), device.getVehicle(), device.getWarehouse(),
                    AlertType.DEVICE_OFFLINE, AlertSeverity.CRITICAL,
                    "IoT device went offline",
                    "Device " + device.getDeviceId() + " disconnected (LWT received).");
        }
    }

    // ---- Queries & Alert Management ----
    @Transactional(readOnly = true)
    public PageResponse<RfidScanResponse> listRfidScans(String rfidTag, Pageable pageable) {
        var page = (rfidTag != null && !rfidTag.isBlank())
                ? rfidRepository.findByRfidTag(rfidTag.trim(), pageable)
                : rfidRepository.findAll(pageable);
        return PageResponse.from(page.map(RfidScanResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<AlertResponse> listAlerts(Boolean acknowledged, Pageable pageable) {
        var page = acknowledged != null
                ? alertRepository.findByAcknowledged(acknowledged, pageable)
                : alertRepository.findAll(pageable);
        return PageResponse.from(page.map(AlertResponse::from));
    }

    @Transactional
    public AlertResponse acknowledgeAlert(Long id) {
        IotAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Alert not found: " + id));
        alert.setAcknowledged(true);
        alert.setAcknowledgedAt(Instant.now());
        SecurityUtils.currentUsername().ifPresent(u -> {
            try { alert.setAcknowledgedBy(identityService.findUserByUsername(u)); } catch (Exception ignored) {}
        });
        return AlertResponse.from(alertRepository.save(alert));
    }

    @Transactional
    public AlertResponse resolveAlert(Long id) {
        IotAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Alert not found: " + id));
        alert.setAcknowledged(true);
        alert.setResolvedAt(Instant.now());
        if (alert.getAcknowledgedAt() == null) alert.setAcknowledgedAt(Instant.now());
        return AlertResponse.from(alertRepository.save(alert));
    }

    private static boolean isInside(Geofence gf, GpsTelemetry point) {
        return TrackingService.haversineMeters(
                gf.getCenterLat().doubleValue(), gf.getCenterLng().doubleValue(),
                point.getLatitude().doubleValue(), point.getLongitude().doubleValue()
        ) <= gf.getRadiusMeters().doubleValue();
    }

    private void raiseAlert(
            String deviceId, Vehicle vehicle, Warehouse warehouse,
            AlertType type, AlertSeverity severity, String title, String message
    ) {
        IotAlert alert = new IotAlert();
        alert.setAlertCode(CodeGenerator.generate("ALT"));
        alert.setDeviceId(deviceId);
        alert.setVehicle(vehicle);
        alert.setWarehouse(warehouse);
        alert.setAlertType(type);
        alert.setSeverity(severity);
        alert.setTitle(title);
        alert.setMessage(message);
        IotAlert saved = alertRepository.save(alert);
        messagingTemplate.convertAndSend("/topic/alerts", AlertResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public long countDevices() { return deviceRepository.count(); }

    @Transactional(readOnly = true)
    public long countOnlineDevices() { return deviceRepository.countByStatus(DeviceStatus.ONLINE); }

    @Transactional(readOnly = true)
    public long countOpenAlerts() { return alertRepository.countByAcknowledgedFalseAndResolvedAtIsNull(); }
}
