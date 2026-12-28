package com.tmswms.iot.api;

import com.tmswms.iot.domain.IotAlert;
import com.tmswms.iot.domain.IotDevice;
import com.tmswms.iot.domain.IotEnums.*;
import com.tmswms.iot.domain.RfidScanEvent;
import com.tmswms.iot.domain.TemperatureTelemetry;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class IotDtos {
    private IotDtos() {}

    public record RegisterDeviceRequest(
            @NotBlank @Size(max = 64) String deviceId,
            @NotNull DeviceType deviceType,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 40) String siteCode,
            Long warehouseId,
            Long vehicleId,
            @Size(max = 40) String firmwareVersion
    ) {}

    public record UpdateDeviceStatusRequest(@NotNull DeviceStatus status) {}

    public record DeviceResponse(
            Long id, String deviceId, DeviceType deviceType, String name, String siteCode,
            Long warehouseId, String warehouseCode, Long vehicleId, String vehiclePlate,
            String firmwareVersion, DeviceStatus status, Instant lastHeartbeatAt,
            String lastSeenIp, boolean active
    ) {
        public static DeviceResponse from(IotDevice d) {
            return new DeviceResponse(
                    d.getId(), d.getDeviceId(), d.getDeviceType(), d.getName(), d.getSiteCode(),
                    d.getWarehouse() != null ? d.getWarehouse().getId() : null,
                    d.getWarehouse() != null ? d.getWarehouse().getCode() : null,
                    d.getVehicle() != null ? d.getVehicle().getId() : null,
                    d.getVehicle() != null ? d.getVehicle().getPlateNumber() : null,
                    d.getFirmwareVersion(), d.getStatus(), d.getLastHeartbeatAt(),
                    d.getLastSeenIp(), d.isActive()
            );
        }
    }

    public record RfidIngestRequest(
            @NotBlank String messageId,
            @NotBlank String deviceId,
            @NotBlank String rfidTag,
            String zoneCode,
            String binCode,
            ScanDirection direction,
            Integer rssi,
            Instant eventTime
    ) {}

    public record RfidScanResponse(
            Long id, String deviceId, String messageId, String rfidTag,
            Long warehouseId, String zoneCode, String binCode, ScanDirection direction,
            Integer rssi, Instant eventTime, Instant receivedAt, ScanProcessingStatus processingStatus
    ) {
        public static RfidScanResponse from(RfidScanEvent e) {
            return new RfidScanResponse(
                    e.getId(), e.getDeviceId(), e.getMessageId(), e.getRfidTag(),
                    e.getWarehouse() != null ? e.getWarehouse().getId() : null,
                    e.getZoneCode(), e.getBinCode(), e.getDirection(),
                    e.getRssi(), e.getEventTime(), e.getReceivedAt(), e.getProcessingStatus()
            );
        }
    }

    public record GpsIngestRequest(
            @NotBlank String messageId,
            @NotBlank String deviceId,
            String vehiclePlate,
            @NotNull BigDecimal latitude,
            @NotNull BigDecimal longitude,
            BigDecimal speedKmh,
            BigDecimal heading,
            BigDecimal altitudeM,
            BigDecimal accuracyM,
            Integer batteryPct,
            Instant recordedAt
    ) {}

    public record DeviceHeartbeatRequest(
            @NotBlank String deviceId,
            @NotNull DeviceStatus status,
            String firmwareVersion,
            String ipAddress,
            Instant timestamp
    ) {}

    public record IngestResult(String status, String messageId, String detail) {}

    public record TemperatureIngestRequest(
            @NotBlank @Size(max = 100) String messageId,
            @NotBlank @Size(max = 64) String deviceId,
            @NotNull @DecimalMin("-55.0") @DecimalMax("125.0") BigDecimal temperatureC,
            @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal humidityPct,
            @Size(max = 40) String zoneCode,
            @Size(max = 30) String sensorType,
            Instant recordedAt
    ) {}

    public record TemperatureTelemetryResponse(
            Long id, String deviceId, String messageId, Long warehouseId, Long vehicleId,
            String zoneCode, BigDecimal temperatureC, BigDecimal humidityPct,
            String sensorType, BigDecimal thresholdMinC, BigDecimal thresholdMaxC,
            boolean outOfRange, Instant recordedAt, Instant receivedAt
    ) {
        public static TemperatureTelemetryResponse from(TemperatureTelemetry t) {
            return new TemperatureTelemetryResponse(
                    t.getId(), t.getDeviceId(), t.getMessageId(),
                    t.getWarehouse() != null ? t.getWarehouse().getId() : null,
                    t.getVehicle() != null ? t.getVehicle().getId() : null,
                    t.getZoneCode(), t.getTemperatureC(), t.getHumidityPct(),
                    t.getSensorType(), t.getThresholdMinC(), t.getThresholdMaxC(),
                    t.isOutOfRange(), t.getRecordedAt(), t.getReceivedAt()
            );
        }
    }

    public record TemperatureThresholdResponse(
            double minC,
            double maxC,
            long alertCooldownSeconds
    ) {}

    public record AlertResponse(
            Long id, String alertCode, String deviceId, Long vehicleId, Long shipmentId,
            Long warehouseId, AlertType alertType, AlertSeverity severity, String title,
            String message, boolean acknowledged, Instant acknowledgedAt,
            Instant resolvedAt, Instant createdAt
    ) {
        public static AlertResponse from(IotAlert a) {
            return new AlertResponse(
                    a.getId(), a.getAlertCode(), a.getDeviceId(),
                    a.getVehicle() != null ? a.getVehicle().getId() : null,
                    a.getShipment() != null ? a.getShipment().getId() : null,
                    a.getWarehouse() != null ? a.getWarehouse().getId() : null,
                    a.getAlertType(), a.getSeverity(), a.getTitle(), a.getMessage(),
                    a.isAcknowledged(), a.getAcknowledgedAt(), a.getResolvedAt(), a.getCreatedAt()
            );
        }
    }
}
