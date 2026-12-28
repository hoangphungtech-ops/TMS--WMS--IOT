package com.tmswms.iot.domain;

public final class IotEnums {
    private IotEnums() {}
    public enum DeviceType { ESP32_RFID, ESP32_GPS, ESP32_TEMPERATURE, SENSOR_GATEWAY }
    public enum DeviceStatus { ONLINE, OFFLINE, MAINTENANCE, DECOMMISSIONED }
    public enum ScanDirection { IN, OUT, CHECK }
    public enum ScanProcessingStatus { PROCESSED, DUPLICATE, UNMATCHED, ERROR }
    public enum AlertType { DEVICE_OFFLINE, OVERSPEED, GEOFENCE_BREACH, UNMATCHED_RFID, TEMPERATURE_OUT_OF_RANGE, LOW_STOCK, ROUTE_DELAY }
    public enum AlertSeverity { INFO, WARNING, CRITICAL }
}
