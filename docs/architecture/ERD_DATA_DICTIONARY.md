# ERD & Data Dictionary — TMS-WMS-IoT

Database: **MySQL 8.4**, charset `utf8mb4`, collation `utf8mb4_0900_ai_ci`, engine `InnoDB`, timezone `Asia/Ho_Chi_Minh`.

## 1. Entity Relationship Diagram

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned_to

    warehouses ||--o{ warehouse_zones : contains
    warehouse_zones ||--o{ warehouse_bins : contains

    warehouses ||--o{ stock_balances : tracks
    warehouse_bins ||--o{ stock_balances : stores
    products ||--o{ stock_balances : balanced_by

    warehouses ||--o{ warehouse_orders : processes
    warehouse_orders ||--o{ warehouse_order_lines : includes
    products ||--o{ warehouse_order_lines : references

    warehouses ||--o{ inventory_transactions : records
    inventory_transactions ||--o{ inventory_movements : contains
    products ||--o{ inventory_movements : moves

    users ||--o| drivers : linked_to
    vehicles ||--o{ trips : assigned_to
    drivers ||--o{ trips : drives
    warehouse_orders ||--o{ shipments : fulfills
    trips ||--o{ trip_stops : includes
    shipments ||--o{ trip_stops : stopped_at
    shipments ||--o| delivery_proofs : verified_by

    warehouses ||--o{ iot_devices : hosts
    vehicles ||--o{ iot_devices : carries
    vehicles ||--o{ gps_telemetry : emits
    trips ||--o{ gps_telemetry : tracks
    warehouses ||--o{ geofences : defines
    warehouses ||--o{ rfid_scan_events : observes
```

## 2. Data Dictionary

### Identity
- `roles`: `id` PK, `code` UNIQUE (`ADMIN`, `WAREHOUSE_MANAGER`, `WAREHOUSE_STAFF`, `DISPATCHER`, `DRIVER`, `IOT_VIEWER`), `name`, `description`, timestamps.
- `users`: `id` PK, `username` UNIQUE, `email` UNIQUE, `password_hash` (BCrypt), `full_name`, `phone`, `active`, `last_login_at`, audit columns.
- `user_roles`: `(user_id, role_id)` PK, FKs to `users`, `roles`.

### Warehouse
- `warehouses`: `id` PK, `code` UNIQUE, `name`, `address`, `latitude`, `longitude`, `timezone`, `active`, audit columns.
- `warehouse_zones`: `id` PK, `warehouse_id` FK, `code`, `name`, `zone_type` (`RECEIVING|STORAGE|PICKING|PACKING|DISPATCH|COLD`), `active`, UNIQUE `(warehouse_id, code)`.
- `warehouse_bins`: `id` PK, `zone_id` FK, `code`, `aisle`, `rack`, `level`, `max_weight_kg`, `max_volume_m3`, `bin_status` (`AVAILABLE|OCCUPIED|LOCKED|MAINTENANCE`), `active`, UNIQUE `(zone_id, code)`.

### Inventory & WMS Orders
- `products`: `id` PK, `sku` UNIQUE, `name`, `description`, `category`, `unit_of_measure`, `barcode` UNIQUE, `rfid_tag` UNIQUE, `weight_kg`, `volume_m3`, `min_stock_threshold`, `active`, audit columns.
- `stock_balances`: `id` PK, `warehouse_id` FK, `bin_id` FK, `product_id` FK, `lot_number` (default `''`), `quantity_on_hand` DECIMAL(15,3), `quantity_reserved` DECIMAL(15,3), `version` BIGINT, UNIQUE `(bin_id, product_id, lot_number)`, CHECK non-negative & `reserved <= on_hand`.
- `warehouse_orders`: `id` PK, `order_code` UNIQUE, `order_type` (`INBOUND|OUTBOUND`), `status` (`DRAFT|RECEIVED|PUTAWAY|PICKING|PACKED|DISPATCHED|CANCELLED`), `warehouse_id` FK, `partner_name`, `external_ref`, `notes`, `scheduled_at`, `completed_at`, audit columns.
- `warehouse_order_lines`: `id` PK, `order_id` FK, `product_id` FK, `lot_number`, `expected_qty`, `processed_qty`, `target_bin_id` FK nullable, `status` (`PENDING|PARTIAL|COMPLETED`).
- `inventory_transactions`: `id` PK, `transaction_code` UNIQUE, `transaction_type` (`RECEIPT|PUTAWAY|PICK|PACK|DISPATCH|TRANSFER|ADJUSTMENT|RETURN`), `status` (`DRAFT|CONFIRMED|CANCELLED`), `warehouse_id` FK, `reference_type`, `reference_code`, `notes`, `performed_by` FK `users`, `performed_at`.
- `inventory_movements`: `id` PK, `transaction_id` FK, `product_id` FK, `from_bin_id` FK nullable, `to_bin_id` FK nullable, `lot_number`, `quantity` > 0, `unit_cost`, `rfid_tag`, `idempotency_key` UNIQUE nullable, `created_at`.

### Fleet
- `vehicles`: `id` PK, `plate_number` UNIQUE, `vehicle_type` (`TRUCK|VAN|CONTAINER|MOTORBIKE`), `brand`, `model`, `capacity_kg`, `capacity_m3`, `status` (`AVAILABLE|ASSIGNED|IN_TRANSIT|MAINTENANCE|INACTIVE`), `active`, audit columns.
- `drivers`: `id` PK, `driver_code` UNIQUE, `user_id` FK nullable UNIQUE, `full_name`, `phone`, `license_number` UNIQUE, `license_class`, `license_expiry`, `status` (`AVAILABLE|ON_TRIP|OFF_DUTY|INACTIVE`), `active`, audit columns.

### Transport (TMS)
- `shipments`: `id` PK, `shipment_code` UNIQUE, `warehouse_order_id` FK nullable, `origin_warehouse_id` FK nullable, `origin_address`, `destination_name`, `destination_address`, `destination_lat`, `destination_lng`, `cargo_weight_kg`, `cargo_volume_m3`, `priority` (`LOW|NORMAL|HIGH|URGENT`), `status` (`CREATED|PLANNED|ASSIGNED|PICKED_UP|IN_TRANSIT|DELIVERED|FAILED|CANCELLED`), `requested_delivery_at`, `delivered_at`, `notes`, audit columns.
- `trips`: `id` PK, `trip_code` UNIQUE, `vehicle_id` FK nullable, `driver_id` FK nullable, `status` (`PLANNED|DISPATCHED|IN_TRANSIT|COMPLETED|CANCELLED`), `planned_departure_at`, `actual_departure_at`, `planned_arrival_at`, `actual_arrival_at`, `total_distance_km`, `route_polyline`, `notes`, audit columns.
- `trip_stops`: `id` PK, `trip_id` FK, `shipment_id` FK, `stop_sequence`, `stop_type` (`PICKUP|DROPOFF`), `address`, `latitude`, `longitude`, `planned_at`, `arrived_at`, `completed_at`, `status` (`PENDING|ARRIVED|COMPLETED|SKIPPED|FAILED`), UNIQUE `(trip_id, stop_sequence)`.
- `delivery_proofs`: `id` PK, `shipment_id` FK UNIQUE, `trip_id` FK nullable, `recipient_name`, `recipient_phone`, `signature_ref`, `photo_ref`, `notes`, `delivered_at`, `recorded_by` FK `users`, `created_at`.

### IoT, Tracking & Alerts
- `iot_devices`: `id` PK, `device_id` UNIQUE, `device_type` (`ESP32_RFID|ESP32_GPS|SENSOR_GATEWAY`), `name`, `site_code`, `warehouse_id` FK nullable, `vehicle_id` FK nullable, `firmware_version`, `api_key_hash`, `status` (`ONLINE|OFFLINE|MAINTENANCE|DECOMMISSIONED`), `last_heartbeat_at`, `last_seen_ip`, `active`, audit columns.
- `rfid_scan_events`: `id` PK, `device_id`, `message_id`, `rfid_tag`, `warehouse_id` FK nullable, `zone_code`, `bin_code`, `direction` (`IN|OUT|CHECK`), `rssi`, `event_time`, `received_at`, `processing_status` (`PROCESSED|DUPLICATE|UNMATCHED|ERROR`), `raw_payload` JSON, UNIQUE `(device_id, message_id)`.
- `gps_telemetry`: `id` PK, `device_id`, `message_id`, `vehicle_id` FK nullable, `trip_id` FK nullable, `latitude`, `longitude`, `speed_kmh`, `heading`, `altitude_m`, `accuracy_m`, `battery_pct`, `recorded_at`, `received_at`, UNIQUE `(device_id, message_id)`, indexes `(vehicle_id, recorded_at)` & `(trip_id, recorded_at)`.
- `geofences`: `id` PK, `code` UNIQUE, `name`, `warehouse_id` FK nullable, `center_lat`, `center_lng`, `radius_meters`, `active`, audit columns.
- `iot_alerts`: `id` PK, `alert_code` UNIQUE, `device_id`, `vehicle_id` FK nullable, `shipment_id` FK nullable, `warehouse_id` FK nullable, `alert_type` (`DEVICE_OFFLINE|OVERSPEED|GEOFENCE_BREACH|UNMATCHED_RFID|LOW_STOCK|ROUTE_DELAY`), `severity` (`INFO|WARNING|CRITICAL`), `title`, `message`, `acknowledged`, `acknowledged_by` FK nullable, `acknowledged_at`, `resolved_at`, `created_at`.

### Audit
- `audit_logs`: `id` PK, `correlation_id`, `actor_user_id`, `actor_username`, `module_name`, `action`, `entity_type`, `entity_id`, `before_json` JSON, `after_json` JSON, `ip_address`, `created_at`, indexes `(entity_type, entity_id)` & `(created_at)`.
