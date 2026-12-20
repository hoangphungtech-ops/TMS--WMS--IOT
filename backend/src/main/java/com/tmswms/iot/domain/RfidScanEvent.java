package com.tmswms.iot.domain;

import com.tmswms.iot.domain.IotEnums.ScanDirection;
import com.tmswms.iot.domain.IotEnums.ScanProcessingStatus;
import com.tmswms.warehouse.domain.Warehouse;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "rfid_scan_events", uniqueConstraints = @UniqueConstraint(columnNames = {"device_id", "message_id"}))
public class RfidScanEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_id", nullable = false, length = 64)
    private String deviceId;

    @Column(name = "message_id", nullable = false, length = 100)
    private String messageId;

    @Column(name = "rfid_tag", nullable = false, length = 100)
    private String rfidTag;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id")
    private Warehouse warehouse;

    @Column(name = "zone_code", length = 40)
    private String zoneCode;

    @Column(name = "bin_code", length = 50)
    private String binCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private ScanDirection direction = ScanDirection.CHECK;

    private Integer rssi;

    @Column(name = "event_time", nullable = false)
    private Instant eventTime;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false, length = 25)
    private ScanProcessingStatus processingStatus;

    @Column(name = "raw_payload", columnDefinition = "TEXT")
    private String rawPayload;

    public Long getId() { return id; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public String getRfidTag() { return rfidTag; }
    public void setRfidTag(String rfidTag) { this.rfidTag = rfidTag; }
    public Warehouse getWarehouse() { return warehouse; }
    public void setWarehouse(Warehouse warehouse) { this.warehouse = warehouse; }
    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
    public String getBinCode() { return binCode; }
    public void setBinCode(String binCode) { this.binCode = binCode; }
    public ScanDirection getDirection() { return direction; }
    public void setDirection(ScanDirection direction) { this.direction = direction; }
    public Integer getRssi() { return rssi; }
    public void setRssi(Integer rssi) { this.rssi = rssi; }
    public Instant getEventTime() { return eventTime; }
    public void setEventTime(Instant eventTime) { this.eventTime = eventTime; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
    public ScanProcessingStatus getProcessingStatus() { return processingStatus; }
    public void setProcessingStatus(ScanProcessingStatus processingStatus) { this.processingStatus = processingStatus; }
    public String getRawPayload() { return rawPayload; }
    public void setRawPayload(String rawPayload) { this.rawPayload = rawPayload; }
}
