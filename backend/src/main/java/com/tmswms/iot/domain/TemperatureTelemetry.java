package com.tmswms.iot.domain;

import com.tmswms.fleet.domain.Vehicle;
import com.tmswms.warehouse.domain.Warehouse;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "temperature_telemetry", uniqueConstraints = @UniqueConstraint(columnNames = {"device_id", "message_id"}))
public class TemperatureTelemetry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_id", nullable = false, length = 64)
    private String deviceId;

    @Column(name = "message_id", nullable = false, length = 100)
    private String messageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id")
    private Warehouse warehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Column(name = "zone_code", length = 40)
    private String zoneCode;

    @Column(name = "temperature_c", nullable = false, precision = 6, scale = 2)
    private BigDecimal temperatureC;

    @Column(name = "humidity_pct", precision = 5, scale = 2)
    private BigDecimal humidityPct;

    @Column(name = "sensor_type", nullable = false, length = 30)
    private String sensorType = "DS18B20";

    @Column(name = "threshold_min_c", precision = 6, scale = 2)
    private BigDecimal thresholdMinC;

    @Column(name = "threshold_max_c", precision = 6, scale = 2)
    private BigDecimal thresholdMaxC;

    @Column(name = "out_of_range", nullable = false)
    private boolean outOfRange;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Column(name = "raw_payload", columnDefinition = "TEXT")
    private String rawPayload;

    public Long getId() { return id; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public Warehouse getWarehouse() { return warehouse; }
    public void setWarehouse(Warehouse warehouse) { this.warehouse = warehouse; }
    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
    public BigDecimal getTemperatureC() { return temperatureC; }
    public void setTemperatureC(BigDecimal temperatureC) { this.temperatureC = temperatureC; }
    public BigDecimal getHumidityPct() { return humidityPct; }
    public void setHumidityPct(BigDecimal humidityPct) { this.humidityPct = humidityPct; }
    public String getSensorType() { return sensorType; }
    public void setSensorType(String sensorType) { this.sensorType = sensorType; }
    public BigDecimal getThresholdMinC() { return thresholdMinC; }
    public void setThresholdMinC(BigDecimal thresholdMinC) { this.thresholdMinC = thresholdMinC; }
    public BigDecimal getThresholdMaxC() { return thresholdMaxC; }
    public void setThresholdMaxC(BigDecimal thresholdMaxC) { this.thresholdMaxC = thresholdMaxC; }
    public boolean isOutOfRange() { return outOfRange; }
    public void setOutOfRange(boolean outOfRange) { this.outOfRange = outOfRange; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
    public String getRawPayload() { return rawPayload; }
    public void setRawPayload(String rawPayload) { this.rawPayload = rawPayload; }
}
