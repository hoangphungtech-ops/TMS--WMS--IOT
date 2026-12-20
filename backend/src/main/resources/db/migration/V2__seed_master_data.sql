-- Seed reference roles & baseline master data (idempotent-safe initial load)

INSERT INTO roles (code, name, description) VALUES
    ('ADMIN', 'System Administrator', 'Full platform administration including users and audit logs'),
    ('WAREHOUSE_MANAGER', 'Warehouse Manager', 'Manage warehouses, zones, bins, products, orders, and inventory adjustments'),
    ('WAREHOUSE_STAFF', 'Warehouse Staff', 'Execute receiving, putaway, picking, packing, and dispatch operations'),
    ('DISPATCHER', 'Transport Dispatcher', 'Manage fleet, drivers, shipments, trips, and live tracking'),
    ('DRIVER', 'Driver', 'View assigned trips, update delivery statuses, and submit proof of delivery'),
    ('IOT_VIEWER', 'IoT Viewer', 'Read-only monitoring of IoT devices, RFID scans, GPS telemetry, and alerts');

INSERT INTO warehouses (code, name, address, latitude, longitude, timezone, active, created_by, updated_by)
VALUES ('WH-HCM01', 'Ho Chi Minh Central DC', 'Lot A1, Tan Binh Industrial Park, HCMC', 10.8105830, 106.6305120, 'Asia/Ho_Chi_Minh', 1, 'system', 'system');

INSERT INTO warehouse_zones (warehouse_id, code, name, zone_type, active, created_by, updated_by)
SELECT id, 'RCV', 'Receiving Dock', 'RECEIVING', 1, 'system', 'system' FROM warehouses WHERE code = 'WH-HCM01'
UNION ALL
SELECT id, 'STR-A', 'Storage Zone A', 'STORAGE', 1, 'system', 'system' FROM warehouses WHERE code = 'WH-HCM01'
UNION ALL
SELECT id, 'PCK', 'Picking & Packing', 'PICKING', 1, 'system', 'system' FROM warehouses WHERE code = 'WH-HCM01'
UNION ALL
SELECT id, 'DSP', 'Dispatch Staging', 'DISPATCH', 1, 'system', 'system' FROM warehouses WHERE code = 'WH-HCM01';

INSERT INTO warehouse_bins (zone_id, code, aisle, rack, level, max_weight_kg, max_volume_m3, bin_status, active, created_by, updated_by)
SELECT id, 'RCV-01-01', 'R1', '01', '01', 2000.000, 10.0000, 'AVAILABLE', 1, 'system', 'system' FROM warehouse_zones WHERE code = 'RCV'
UNION ALL
SELECT id, 'STR-A-01-01', 'A', '01', '01', 1500.000, 8.0000, 'AVAILABLE', 1, 'system', 'system' FROM warehouse_zones WHERE code = 'STR-A'
UNION ALL
SELECT id, 'STR-A-01-02', 'A', '01', '02', 1500.000, 8.0000, 'AVAILABLE', 1, 'system', 'system' FROM warehouse_zones WHERE code = 'STR-A'
UNION ALL
SELECT id, 'DSP-01-01', 'D1', '01', '01', 2500.000, 12.0000, 'AVAILABLE', 1, 'system', 'system' FROM warehouse_zones WHERE code = 'DSP';

INSERT INTO products (sku, name, description, category, unit_of_measure, barcode, rfid_tag, weight_kg, volume_m3, min_stock_threshold, active, created_by, updated_by) VALUES
    ('SKU-1001', 'Industrial Barcode Scanner', 'Wireless 2D handheld scanner', 'Electronics', 'PCS', '893000100101', 'TAG-SKU-1001', 0.450, 0.0020, 10.000, 1, 'system', 'system'),
    ('SKU-1002', 'Thermal Label Roll 100x150', '500 labels per roll', 'Consumables', 'ROLL', '893000100202', 'TAG-SKU-1002', 0.850, 0.0035, 25.000, 1, 'system', 'system'),
    ('SKU-1003', 'Standard Euro Pallet', 'Heavy duty wooden pallet 1200x800', 'Packaging', 'PCS', '893000100303', 'TAG-SKU-1003', 22.000, 0.1440, 15.000, 1, 'system', 'system');

INSERT INTO vehicles (plate_number, vehicle_type, brand, model, capacity_kg, capacity_m3, status, active, created_by, updated_by) VALUES
    ('51C-123.45', 'TRUCK', 'Isuzu', 'NPR 400', 3500.000, 18.0000, 'AVAILABLE', 1, 'system', 'system'),
    ('51D-678.90', 'VAN', 'Ford', 'Transit Cargo', 1200.000, 9.5000, 'AVAILABLE', 1, 'system', 'system');

INSERT INTO drivers (driver_code, full_name, phone, license_number, license_class, license_expiry, status, active, created_by, updated_by) VALUES
    ('DRV-001', 'Nguyen Van Tai', '0901234567', '790123456789', 'C', '2030-12-31', 'AVAILABLE', 1, 'system', 'system'),
    ('DRV-002', 'Tran Minh Duc', '0909876543', '790987654321', 'B2', '2029-06-30', 'AVAILABLE', 1, 'system', 'system');

INSERT INTO geofences (code, name, warehouse_id, center_lat, center_lng, radius_meters, active, created_by, updated_by)
SELECT 'GF-HCM01', 'Tan Binh DC Perimeter', id, 10.8105830, 106.6305120, 500.00, 1, 'system', 'system' FROM warehouses WHERE code = 'WH-HCM01';

INSERT INTO iot_devices (device_id, device_type, name, site_code, warehouse_id, vehicle_id, firmware_version, status, active, created_by, updated_by)
SELECT 'esp32-rfid-01', 'ESP32_RFID', 'Receiving Gate RFID Reader', 'HCM01', w.id, NULL, '1.0.0', 'OFFLINE', 1, 'system', 'system'
FROM warehouses w WHERE w.code = 'WH-HCM01';

INSERT INTO iot_devices (device_id, device_type, name, site_code, warehouse_id, vehicle_id, firmware_version, status, active, created_by, updated_by)
SELECT 'esp32-gps-01', 'ESP32_GPS', 'Truck 51C-123.45 GPS Tracker', 'HCM01', NULL, v.id, '1.0.0', 'OFFLINE', 1, 'system', 'system'
FROM vehicles v WHERE v.plate_number = '51C-123.45';
