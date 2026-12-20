-- TMS-WMS-IoT Initial Schema (MySQL 8.4, utf8mb4, InnoDB)

-- ========================
-- 1. IDENTITY
-- ========================
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(30),
    active TINYINT(1) NOT NULL DEFAULT 1,
    last_login_at DATETIME(3),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ========================
-- 2. WAREHOUSE
-- ========================
CREATE TABLE warehouses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    address VARCHAR(255) NOT NULL,
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    timezone VARCHAR(50) NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE warehouse_zones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(120) NOT NULL,
    zone_type VARCHAR(30) NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    UNIQUE KEY uk_zone_wh_code (warehouse_id, code),
    CONSTRAINT fk_zone_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE warehouse_bins (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    zone_id BIGINT NOT NULL,
    code VARCHAR(50) NOT NULL,
    aisle VARCHAR(20),
    rack VARCHAR(20),
    level VARCHAR(20),
    max_weight_kg DECIMAL(12, 3),
    max_volume_m3 DECIMAL(12, 4),
    bin_status VARCHAR(25) NOT NULL DEFAULT 'AVAILABLE',
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    UNIQUE KEY uk_bin_zone_code (zone_id, code),
    CONSTRAINT fk_bin_zone FOREIGN KEY (zone_id) REFERENCES warehouse_zones (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ========================
-- 3. INVENTORY & WMS ORDERS
-- ========================
CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(60) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    category VARCHAR(80),
    unit_of_measure VARCHAR(30) NOT NULL DEFAULT 'PCS',
    barcode VARCHAR(80) UNIQUE,
    rfid_tag VARCHAR(100) UNIQUE,
    weight_kg DECIMAL(12, 3) NOT NULL DEFAULT 0.000,
    volume_m3 DECIMAL(12, 4) NOT NULL DEFAULT 0.0000,
    min_stock_threshold DECIMAL(15, 3) NOT NULL DEFAULT 0.000,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE stock_balances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    bin_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    lot_number VARCHAR(60) NOT NULL DEFAULT '',
    quantity_on_hand DECIMAL(15, 3) NOT NULL DEFAULT 0.000,
    quantity_reserved DECIMAL(15, 3) NOT NULL DEFAULT 0.000,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    UNIQUE KEY uk_stock_bin_product_lot (bin_id, product_id, lot_number),
    KEY idx_stock_wh_product (warehouse_id, product_id),
    CONSTRAINT fk_stock_wh FOREIGN KEY (warehouse_id) REFERENCES warehouses (id),
    CONSTRAINT fk_stock_bin FOREIGN KEY (bin_id) REFERENCES warehouse_bins (id),
    CONSTRAINT fk_stock_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT chk_stock_on_hand_non_neg CHECK (quantity_on_hand >= 0),
    CONSTRAINT chk_stock_reserved_non_neg CHECK (quantity_reserved >= 0),
    CONSTRAINT chk_stock_reserved_lte_on_hand CHECK (quantity_reserved <= quantity_on_hand)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE warehouse_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_code VARCHAR(50) NOT NULL UNIQUE,
    order_type VARCHAR(20) NOT NULL,
    status VARCHAR(25) NOT NULL,
    warehouse_id BIGINT NOT NULL,
    partner_name VARCHAR(150),
    external_ref VARCHAR(100),
    notes VARCHAR(500),
    scheduled_at DATETIME(3),
    completed_at DATETIME(3),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    KEY idx_wh_order_status (status, order_type),
    CONSTRAINT fk_wh_order_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE warehouse_order_lines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    lot_number VARCHAR(60) NOT NULL DEFAULT '',
    expected_qty DECIMAL(15, 3) NOT NULL,
    processed_qty DECIMAL(15, 3) NOT NULL DEFAULT 0.000,
    target_bin_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    CONSTRAINT fk_wh_order_line_order FOREIGN KEY (order_id) REFERENCES warehouse_orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_wh_order_line_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_wh_order_line_bin FOREIGN KEY (target_bin_id) REFERENCES warehouse_bins (id),
    CONSTRAINT chk_order_line_expected_pos CHECK (expected_qty > 0),
    CONSTRAINT chk_order_line_processed_non_neg CHECK (processed_qty >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE inventory_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_code VARCHAR(50) NOT NULL UNIQUE,
    transaction_type VARCHAR(25) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
    warehouse_id BIGINT NOT NULL,
    reference_type VARCHAR(40),
    reference_code VARCHAR(60),
    notes VARCHAR(500),
    performed_by BIGINT,
    performed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    KEY idx_inv_tx_wh_date (warehouse_id, performed_at),
    CONSTRAINT fk_inv_tx_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id),
    CONSTRAINT fk_inv_tx_user FOREIGN KEY (performed_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE inventory_movements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    from_bin_id BIGINT,
    to_bin_id BIGINT,
    lot_number VARCHAR(60) NOT NULL DEFAULT '',
    quantity DECIMAL(15, 3) NOT NULL,
    unit_cost DECIMAL(15, 2),
    rfid_tag VARCHAR(100),
    idempotency_key VARCHAR(120) UNIQUE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_inv_mov_product (product_id, created_at),
    CONSTRAINT fk_inv_mov_tx FOREIGN KEY (transaction_id) REFERENCES inventory_transactions (id) ON DELETE CASCADE,
    CONSTRAINT fk_inv_mov_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_inv_mov_from_bin FOREIGN KEY (from_bin_id) REFERENCES warehouse_bins (id),
    CONSTRAINT fk_inv_mov_to_bin FOREIGN KEY (to_bin_id) REFERENCES warehouse_bins (id),
    CONSTRAINT chk_inv_mov_qty_pos CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ========================
-- 4. FLEET
-- ========================
CREATE TABLE vehicles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plate_number VARCHAR(30) NOT NULL UNIQUE,
    vehicle_type VARCHAR(25) NOT NULL,
    brand VARCHAR(60),
    model VARCHAR(60),
    capacity_kg DECIMAL(12, 3) NOT NULL DEFAULT 0.000,
    capacity_m3 DECIMAL(12, 4) NOT NULL DEFAULT 0.0000,
    status VARCHAR(25) NOT NULL DEFAULT 'AVAILABLE',
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE drivers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    driver_code VARCHAR(40) NOT NULL UNIQUE,
    user_id BIGINT UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    license_number VARCHAR(60) NOT NULL UNIQUE,
    license_class VARCHAR(20) NOT NULL,
    license_expiry DATE,
    status VARCHAR(25) NOT NULL DEFAULT 'AVAILABLE',
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    CONSTRAINT fk_driver_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ========================
-- 5. TRANSPORT (TMS)
-- ========================
CREATE TABLE shipments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    shipment_code VARCHAR(50) NOT NULL UNIQUE,
    warehouse_order_id BIGINT,
    origin_warehouse_id BIGINT,
    origin_address VARCHAR(255) NOT NULL,
    destination_name VARCHAR(150) NOT NULL,
    destination_address VARCHAR(255) NOT NULL,
    destination_lat DECIMAL(10, 7),
    destination_lng DECIMAL(10, 7),
    cargo_weight_kg DECIMAL(12, 3) NOT NULL DEFAULT 0.000,
    cargo_volume_m3 DECIMAL(12, 4) NOT NULL DEFAULT 0.0000,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    status VARCHAR(25) NOT NULL DEFAULT 'CREATED',
    requested_delivery_at DATETIME(3),
    delivered_at DATETIME(3),
    notes VARCHAR(500),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    KEY idx_shipment_status (status),
    CONSTRAINT fk_shipment_wh_order FOREIGN KEY (warehouse_order_id) REFERENCES warehouse_orders (id),
    CONSTRAINT fk_shipment_origin_wh FOREIGN KEY (origin_warehouse_id) REFERENCES warehouses (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE trips (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trip_code VARCHAR(50) NOT NULL UNIQUE,
    vehicle_id BIGINT,
    driver_id BIGINT,
    status VARCHAR(25) NOT NULL DEFAULT 'PLANNED',
    planned_departure_at DATETIME(3),
    actual_departure_at DATETIME(3),
    planned_arrival_at DATETIME(3),
    actual_arrival_at DATETIME(3),
    total_distance_km DECIMAL(10, 2),
    route_polyline TEXT,
    notes VARCHAR(500),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    KEY idx_trip_status (status),
    CONSTRAINT fk_trip_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_trip_driver FOREIGN KEY (driver_id) REFERENCES drivers (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE trip_stops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trip_id BIGINT NOT NULL,
    shipment_id BIGINT NOT NULL,
    stop_sequence INT NOT NULL,
    stop_type VARCHAR(20) NOT NULL,
    address VARCHAR(255) NOT NULL,
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    planned_at DATETIME(3),
    arrived_at DATETIME(3),
    completed_at DATETIME(3),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    UNIQUE KEY uk_trip_stop_seq (trip_id, stop_sequence),
    CONSTRAINT fk_trip_stop_trip FOREIGN KEY (trip_id) REFERENCES trips (id) ON DELETE CASCADE,
    CONSTRAINT fk_trip_stop_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE delivery_proofs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    shipment_id BIGINT NOT NULL UNIQUE,
    trip_id BIGINT,
    recipient_name VARCHAR(120) NOT NULL,
    recipient_phone VARCHAR(30),
    signature_ref VARCHAR(255),
    photo_ref VARCHAR(255),
    notes VARCHAR(500),
    delivered_at DATETIME(3) NOT NULL,
    recorded_by BIGINT,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_pod_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (id),
    CONSTRAINT fk_pod_trip FOREIGN KEY (trip_id) REFERENCES trips (id),
    CONSTRAINT fk_pod_user FOREIGN KEY (recorded_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ========================
-- 6. IOT, TRACKING & ALERTS
-- ========================
CREATE TABLE iot_devices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id VARCHAR(64) NOT NULL UNIQUE,
    device_type VARCHAR(30) NOT NULL,
    name VARCHAR(120) NOT NULL,
    site_code VARCHAR(40) NOT NULL,
    warehouse_id BIGINT,
    vehicle_id BIGINT,
    firmware_version VARCHAR(40),
    api_key_hash VARCHAR(255),
    status VARCHAR(25) NOT NULL DEFAULT 'OFFLINE',
    last_heartbeat_at DATETIME(3),
    last_seen_ip VARCHAR(64),
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    CONSTRAINT fk_device_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id),
    CONSTRAINT fk_device_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE rfid_scan_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id VARCHAR(64) NOT NULL,
    message_id VARCHAR(100) NOT NULL,
    rfid_tag VARCHAR(100) NOT NULL,
    warehouse_id BIGINT,
    zone_code VARCHAR(40),
    bin_code VARCHAR(50),
    direction VARCHAR(15) NOT NULL DEFAULT 'CHECK',
    rssi INT,
    event_time DATETIME(3) NOT NULL,
    received_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    processing_status VARCHAR(25) NOT NULL,
    raw_payload TEXT,
    UNIQUE KEY uk_rfid_device_msg (device_id, message_id),
    KEY idx_rfid_tag_time (rfid_tag, event_time),
    CONSTRAINT fk_rfid_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE geofences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    warehouse_id BIGINT,
    center_lat DECIMAL(10, 7) NOT NULL,
    center_lng DECIMAL(10, 7) NOT NULL,
    radius_meters DECIMAL(10, 2) NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    created_by VARCHAR(60),
    updated_by VARCHAR(60),
    CONSTRAINT fk_geofence_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id),
    CONSTRAINT chk_geofence_radius_pos CHECK (radius_meters > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE gps_telemetry (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id VARCHAR(64) NOT NULL,
    message_id VARCHAR(100) NOT NULL,
    vehicle_id BIGINT,
    trip_id BIGINT,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    speed_kmh DECIMAL(6, 2) NOT NULL DEFAULT 0.00,
    heading DECIMAL(6, 2),
    altitude_m DECIMAL(8, 2),
    accuracy_m DECIMAL(6, 2),
    battery_pct INT,
    recorded_at DATETIME(3) NOT NULL,
    received_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_gps_device_msg (device_id, message_id),
    KEY idx_gps_vehicle_time (vehicle_id, recorded_at),
    KEY idx_gps_trip_time (trip_id, recorded_at),
    CONSTRAINT fk_gps_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_gps_trip FOREIGN KEY (trip_id) REFERENCES trips (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE iot_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    alert_code VARCHAR(50) NOT NULL UNIQUE,
    device_id VARCHAR(64),
    vehicle_id BIGINT,
    shipment_id BIGINT,
    warehouse_id BIGINT,
    alert_type VARCHAR(30) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500) NOT NULL,
    acknowledged TINYINT(1) NOT NULL DEFAULT 0,
    acknowledged_by BIGINT,
    acknowledged_at DATETIME(3),
    resolved_at DATETIME(3),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_alert_open (acknowledged, severity, created_at),
    CONSTRAINT fk_alert_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_alert_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (id),
    CONSTRAINT fk_alert_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouses (id),
    CONSTRAINT fk_alert_ack_user FOREIGN KEY (acknowledged_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ========================
-- 7. AUDIT
-- ========================
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    correlation_id VARCHAR(64),
    actor_user_id BIGINT,
    actor_username VARCHAR(60),
    module_name VARCHAR(40) NOT NULL,
    action VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(80),
    before_json TEXT,
    after_json TEXT,
    ip_address VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_audit_entity (entity_type, entity_id),
    KEY idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
