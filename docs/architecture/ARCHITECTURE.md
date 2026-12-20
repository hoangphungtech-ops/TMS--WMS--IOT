# TMS-WMS-IoT — Modular Monolith Architecture

## 1. Architectural Style
The backend (`backend/`) is implemented as a **Modular Monolith** on **Spring Boot 3.5.9 / Java 25 LTS / MySQL 8.4 / Eclipse Mosquitto**, paired with a **React + TypeScript + Vite** frontend (`frontend/`) and ESP32-compatible MQTT IoT devices/simulators (`iot/`).

Why Modular Monolith:
- Fits the target 4 CPU / 12 GB host RAM budget without microservice operational overhead.
- Enforces strict module boundaries via package structure and **ArchUnit** tests so individual modules can later be extracted if scale requires.
- Allows strong ACID transactions where strictly required (e.g., WMS inventory balance deduction + movement log).

## 2. Package & Module Layout (`com.tmswms.*`)
Reusing the existing 10 packages plus a strictly technical `common` kernel:

- `common` — cross-cutting technical primitives only (`BaseAuditableEntity`, `ApiException`, `GlobalExceptionHandler` RFC 7807 `ProblemDetail`, `PageResponse`, `CorrelationIdFilter`, `SecurityUtils`, `OpenApiConfig`).
- `config` — Spring application configuration (`SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, `CorsConfig`, `JacksonConfig`, `JpaAuditingConfig`, `WebSocketConfig`, `MqttConfig`).
- `identity` — Users, Roles, Authentication (JWT login/refresh), RBAC management.
- `warehouse` — Warehouses, Zones, Bins/Locations, capacity & status.
- `inventory` — Products/SKUs, Stock Balances, Inventory Transactions & Movements, Inbound/Outbound Warehouse Orders (Receive, Putaway, Pick, Pack, Dispatch), Low-stock events.
- `fleet` — Vehicles, Drivers, availability & maintenance states.
- `transport` — Shipments/Transport Orders, Trips, Trip Stops, Vehicle/Driver Assignment, Delivery Status transitions, Proof of Delivery (POD).
- `tracking` — GPS Telemetry storage & latest location queries, Geofences, Trip track history.
- `iot` — IoT Device Registry, Heartbeat/LWT tracking, RFID Scan Ingestion, MQTT Adapter, Idempotency guard, Alert engine & WebSocket push.
- `reporting` — Read-only KPI dashboards & operational aggregations across WMS, TMS, Fleet, and IoT.
- `audit` — Immutable Audit Logs populated via application events and explicit service hooks.

## 3. Internal Layering per Module
Each business module follows clean 4-layer separation:
- `api/` — REST Controllers, Request/Response DTOs, validation annotations (`@Valid`). Never expose JPA entities.
- `application/` — `@Service` use cases, transaction boundaries (`@Transactional`), domain event publishing, public module facades.
- `domain/` — JPA Entities, Value Objects, Enums, State transition rules, Domain exceptions.
- `infrastructure/` — Spring Data JPA Repositories, external adapters (MQTT, WebSocket, storage).

## 4. Module Dependency Map

```mermaid
flowchart TD
    COMMON["common & config"]
    ID["identity"]
    WH["warehouse"]
    INV["inventory"]
    FLEET["fleet"]
    TRANS["transport"]
    TRACK["tracking"]
    IOT["iot"]
    REP["reporting"]
    AUD["audit"]

    INV --> WH
    INV --> ID
    TRANS --> WH
    TRANS --> INV
    TRANS --> FLEET
    TRANS --> ID
    TRACK --> FLEET
    TRACK --> TRANS
    IOT --> WH
    IOT --> INV
    IOT --> FLEET
    IOT --> TRACK
    REP --> WH
    REP --> INV
    REP --> FLEET
    REP --> TRANS
    REP --> TRACK
    REP --> IOT
    AUD -. "ApplicationEvent" .-> ID
    AUD -. "ApplicationEvent" .-> INV
    AUD -. "ApplicationEvent" .-> TRANS
    AUD -. "ApplicationEvent" .-> IOT
```

### Dependency Rules (enforced by ArchUnit)
1. `common` must NOT depend on any business module.
2. `identity`, `warehouse`, `fleet` are core master-data modules with no dependency on `inventory`, `transport`, `tracking`, `iot`, or `reporting`.
3. No cyclic dependencies between modules.
4. Controllers (`..api..`) must NOT directly access Spring Data repositories (`..infrastructure..`).
5. Entities (`..domain..`) must NOT be returned directly from REST controllers.
6. Cross-module mutations occur via application service facades or Spring `ApplicationEvent`s.

## 5. Concurrency, Transactions & Data Integrity
- **Inventory Anti-Negative Guard:**
  - Database `CHECK (quantity_on_hand >= 0 AND quantity_reserved >= 0 AND quantity_reserved <= quantity_on_hand)`.
  - Application acquires **PESSIMISTIC_WRITE** (`SELECT ... FOR UPDATE`) on `stock_balances` rows ordered deterministically by `(bin_id, product_id, lot_number)` to prevent deadlocks and lost updates.
  - Optimistic locking `@Version` column as an additional safety net.
- **State Machines:**
  - Warehouse Orders: `DRAFT -> RECEIVED -> PUTAWAY -> PICKING -> PACKED -> DISPATCHED` (or `CANCELLED` before dispatch).
  - Shipments: `CREATED -> PLANNED -> ASSIGNED -> PICKED_UP -> IN_TRANSIT -> DELIVERED` (or `FAILED`/`CANCELLED`).
  - Trips: `PLANNED -> DISPATCHED -> IN_TRANSIT -> COMPLETED` (or `CANCELLED`).
- **MQTT Idempotency:**
  - Unique composite constraint `(device_id, message_id)` on `rfid_scan_events` and `gps_telemetry`. Duplicate messages are classified safely as `DUPLICATE` without side effects.

## 6. Security Model
- Stateless **JWT Bearer Authentication** (HMAC-SHA256 with externalized secret via env var `JWT_SECRET`, minimum 256-bit).
- Password hashing with **BCrypt**.
- **Backend RBAC** enforced with `@EnableMethodSecurity` and `@PreAuthorize`:
  - `ADMIN`: full access including user/role management & audit logs.
  - `WAREHOUSE_MANAGER`: warehouses, zones, bins, products, orders, inventory adjustments, reports, alerts.
  - `WAREHOUSE_STAFF`: read warehouse/products/stock, execute receive/putaway/pick/pack/dispatch.
  - `DISPATCHER`: fleet, drivers, shipments, trips, assignments, tracking, reports, alerts.
  - `DRIVER`: view own trips/shipments, update delivery status, submit POD.
  - `IOT_VIEWER`: read-only IoT devices, RFID scans, GPS telemetry, alerts, reports.
- **Actuator:** `/actuator/health` and `/actuator/info` exposed publicly without details; all other endpoints require authentication.
- **CORS:** Explicit allowlist configured via `APP_CORS_ALLOWED_ORIGINS`.
- **Mosquitto MQTT:** Anonymous access disabled in broker config, username/password + ACL per device/backend topic scope.

## 7. Observability
- `CorrelationIdFilter` propagates/generates `X-Correlation-Id` on every HTTP request and places it into SLF4J MDC.
- Structured log pattern includes timestamp, level, correlationId, logger, and message.
- Graceful shutdown enabled (`server.shutdown: graceful`).
