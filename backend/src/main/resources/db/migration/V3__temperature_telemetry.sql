-- Temperature telemetry storage & default cold-chain sensor registration (UTC timestamps)

CREATE TABLE temperature_telemetry (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id VARCHAR(64) NOT NULL,
    message_id VARCHAR(100) NOT NULL,
    warehouse_id BIGINT,
    vehicle_id BIGINT,
    zone_code VARCHAR(40),
    temperature_c DECIMAL(6, 2) NOT NULL,
    humidity_pct DECIMAL(5, 2),
    sensor_type VARCHAR(30) NOT NULL DEFAULT 'DS18B20',
    threshold_min_c DECIMAL(6, 2),
    threshold_max_c DECIMAL(6, 2),
    out_of_range TINYINT(1) NOT NULL DEFAULT 0,
    recorded_at DATETIME(3) NOT NULL,
    received_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    raw_payload TEXT,
    UNIQUE KEY uk_temp_device_msg (device_id, message_id),
    KEY idx_temp_device_time (device_id, recorded_at),
    KEY idx_temp_wh_time (warehouse_id, recorded_at),
    KEY idx_temp_oor_time (out_of_range, recorded_at),
    CONSTRAINT fk_temp_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id),
    CONSTRAINT fk_temp_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT chk_temp_ds18b20_range CHECK (temperature_c >= -55.00 AND temperature_c <= 125.00),
    CONSTRAINT chk_temp_humidity_range CHECK (humidity_pct IS NULL OR (humidity_pct >= 0.00 AND humidity_pct <= 100.00))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO iot_devices (device_id, device_type, name, site_code, warehouse_id, vehicle_id, firmware_version, status, active, created_by, updated_by)
SELECT 'esp32-temp-01', 'ESP32_TEMPERATURE', 'Cold Storage DS18B20 Sensor', 'HCM01', w.id, NULL, '1.0.0', 'OFFLINE', 1, 'system', 'system'
FROM warehouses w
WHERE w.code = 'WH-HCM01'
  AND NOT EXISTS (SELECT 1 FROM iot_devices WHERE device_id = 'esp32-temp-01');
