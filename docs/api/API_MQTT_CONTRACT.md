# API & MQTT Contract — TMS-WMS-IoT

## 1. REST API Conventions
- Base prefix: `/api/v1`
- Auth: `Authorization: Bearer <jwt>`
- Correlation ID header: `X-Correlation-Id` (echoed on every response)
- Standard error format: **RFC 7807 `ProblemDetail`** (`type`, `title`, `status`, `detail`, `instance`, `correlationId`, `timestamp`, optional `errors` field map for validation failures).
- Pagination: `?page=0&size=20&sort=id,desc` returning `{ content, page, size, totalElements, totalPages, first, last }`.
- Interactive docs: `/swagger-ui.html`, `/v3/api-docs`.

## 2. REST Endpoints Summary

### Identity & Auth
- `POST /api/v1/auth/login` — Public. Returns `{ accessToken, expiresIn, user }`.
- `GET  /api/v1/auth/me` — Authenticated user profile & roles.
- `GET/POST /api/v1/users`, `PATCH /api/v1/users/{id}/status`, `PUT /api/v1/users/{id}/roles` — `ADMIN`.
- `GET /api/v1/roles` — `ADMIN`.

### Warehouse
- `GET/POST /api/v1/warehouses`, `GET/PUT /api/v1/warehouses/{id}`
- `GET/POST /api/v1/warehouses/{warehouseId}/zones`, `PUT /api/v1/zones/{id}`
- `GET/POST /api/v1/zones/{zoneId}/bins`, `PUT /api/v1/bins/{id}`

### Inventory & WMS Orders
- `GET/POST /api/v1/products`, `GET/PUT /api/v1/products/{id}`
- `GET /api/v1/inventory/balances` (filters: `warehouseId`, `zoneId`, `binId`, `productId`, `lowStockOnly`)
- `GET /api/v1/inventory/transactions`, `GET /api/v1/inventory/movements`
- `POST /api/v1/inventory/receive` — Receive stock into receiving bin.
- `POST /api/v1/inventory/putaway` — Move stock from receiving bin to storage bin.
- `POST /api/v1/inventory/transfer` — Move stock between bins (atomic, anti-negative).
- `POST /api/v1/inventory/adjust` — Adjust stock with reason (manager/admin only).
- `POST /api/v1/inventory/dispatch` — Deduct stock for outbound dispatch (atomic, anti-negative).
- `GET/POST /api/v1/warehouse-orders`, `GET /api/v1/warehouse-orders/{id}`
- `POST /api/v1/warehouse-orders/{id}/receive` | `/putaway` | `/pick` | `/pack` | `/dispatch` | `/cancel`

### Fleet
- `GET/POST /api/v1/vehicles`, `GET/PUT /api/v1/vehicles/{id}`, `PATCH /api/v1/vehicles/{id}/status`
- `GET/POST /api/v1/drivers`, `GET/PUT /api/v1/drivers/{id}`, `PATCH /api/v1/drivers/{id}/status`

### Transport (TMS)
- `GET/POST /api/v1/shipments`, `GET/PUT /api/v1/shipments/{id}`, `PATCH /api/v1/shipments/{id}/status`
- `POST /api/v1/shipments/{id}/pod` — Record Proof of Delivery.
- `GET /api/v1/shipments/{id}/pod`
- `GET/POST /api/v1/trips`, `GET/PUT /api/v1/trips/{id}`
- `POST /api/v1/trips/{id}/assign` — Assign vehicle & driver.
- `POST /api/v1/trips/{id}/stops` — Add/reorder shipment stops.
- `POST /api/v1/trips/{id}/dispatch` | `/start` | `/complete` | `/cancel`
- `PATCH /api/v1/trip-stops/{stopId}/status`

### Tracking & Geofences
- `GET /api/v1/tracking/vehicles/latest` — Latest GPS point per active vehicle.
- `GET /api/v1/tracking/vehicles/{vehicleId}/history?from=...&to=...`
- `GET /api/v1/tracking/trips/{tripId}/route`
- `GET/POST /api/v1/geofences`, `PUT /api/v1/geofences/{id}`

### IoT & Alerts
- `GET/POST /api/v1/iot/devices`, `GET/PUT /api/v1/iot/devices/{id}`, `PATCH /api/v1/iot/devices/{id}/status`
- `GET /api/v1/iot/rfid-scans`
- `POST /api/v1/iot/rfid-scans/ingest` — HTTP fallback/test ingestion (same idempotent service as MQTT).
- `POST /api/v1/iot/gps/ingest` — HTTP fallback/test ingestion.
- `GET /api/v1/alerts`, `POST /api/v1/alerts/{id}/acknowledge`, `POST /api/v1/alerts/{id}/resolve`

### Reporting & Audit
- `GET /api/v1/reports/dashboard` — Consolidated KPI summary (WMS, TMS, Fleet, IoT, Alerts).
- `GET /api/v1/reports/inventory-summary`
- `GET /api/v1/reports/transport-summary`
- `GET /api/v1/audit-logs` — `ADMIN` only.

### Real-time WebSocket (STOMP)
- Endpoint: `/ws` (SockJS fallback enabled)
- Topics:
  - `/topic/tracking/gps` — live GPS position updates
  - `/topic/iot/rfid` — live RFID scan events
  - `/topic/alerts` — live alert notifications

## 3. MQTT Contract (Eclipse Mosquitto v2)

### Broker Ports
- Dev: `tcp://localhost:1883` (bound to internal/local network)
- Auth: `allow_anonymous false`, username/password + ACL

### Topic Convention
| Direction | Topic | QoS | Retain | Purpose |
|---|---|---|---|---|
| Device -> Broker | `tmswms/v1/{siteCode}/rfid/{deviceId}/scan` | 1 | false | RFID tag scan event |
| Device -> Broker | `tmswms/v1/{siteCode}/gps/{deviceId}/telemetry` | 1 | false | GPS coordinates & speed |
| Device -> Broker | `tmswms/v1/{siteCode}/devices/{deviceId}/status` | 1 | true | Heartbeat & LWT (`ONLINE`/`OFFLINE`) |
| Backend -> Device | `tmswms/v1/{siteCode}/devices/{deviceId}/cmd` | 1 | false | Remote command (optional) |

### Payload Schemas (JSON, UTF-8, ISO-8601 UTC/Offset timestamps)

**RFID Scan:**
```json
{
  "messageId": "msg-rfid-0001",
  "deviceId": "esp32-rfid-01",
  "rfidTag": "TAG-SKU-0001",
  "zoneCode": "RCV",
  "binCode": "RCV-01-01",
  "direction": "IN",
  "rssi": -48,
  "eventTime": "2026-12-19T14:00:00Z"
}
```

**GPS Telemetry:**
```json
{
  "messageId": "msg-gps-0001",
  "deviceId": "esp32-gps-01",
  "vehiclePlate": "51C-123.45",
  "latitude": 10.776889,
  "longitude": 106.700806,
  "speedKmh": 42.5,
  "heading": 180.0,
  "altitudeM": 12.4,
  "accuracyM": 3.5,
  "batteryPct": 86,
  "recordedAt": "2026-12-19T14:00:05Z"
}
```

**Device Status / Heartbeat / LWT:**
```json
{
  "deviceId": "esp32-gps-01",
  "status": "ONLINE",
  "firmwareVersion": "1.0.0",
  "ipAddress": "192.168.1.50",
  "timestamp": "2026-12-19T14:00:00Z"
}
```

### Reliability & Security Rules
- Every telemetry/scan message must carry unique `messageId` per `deviceId`.
- Backend enforces uniqueness on `(device_id, message_id)` in MySQL (`DUPLICATE` is safely acknowledged without double-processing).
- Unknown `rfidTag` creates an `UNMATCHED` scan record and raises an `UNMATCHED_RFID` warning alert.
- Overspeed (`> 80 km/h` configurable) or geofence breach generates an alert and pushes to `/topic/alerts`.
- LWT (`OFFLINE`) automatically marks `iot_devices.status = OFFLINE` and raises a `DEVICE_OFFLINE` alert.
