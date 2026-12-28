# Phase 2 Runtime Report — TMS-WMS-IoT

**Verification time:** 2026-12-22 04:39 UTC+07:00  
**Mode:** Read-only HTTP/DB checks plus bounded, non-retained MQTT probes. No service restart/recreate was performed.

| Area | Status | Evidence | Notes |
|---|---|---|---|
| Backend container | PASS | Running, healthy, restart count 0. | Existing service left running. |
| Frontend container | PASS | Running, healthy, restart count 0. | Existing service left running. |
| Mosquitto container | PASS | Running, healthy, restart count 0. | No broker restart was needed. |
| MySQL container | PASS | Running, healthy, restart count 0; `tms-wms-mysql-data` remains mounted at `/var/lib/mysql`. | No destructive database command was run. |
| Backend health/readiness/liveness | PASS | Each GET returned HTTP 200 and status `UP`. | Live service responds. |
| Frontend HTTP | PASS | `GET /` and `/healthz` returned HTTP 200. | Nginx serves the frontend. |
| Frontend API proxy | PASS (anonymous path) | `GET /api/v1/reports/dashboard` via port 3000 returned 401; Nginx config proxies `/api/` to backend. | Confirms protected route reaches an auth response; no authenticated page workflow was run. |
| Protected REST authentication | PASS (anonymous sample) | `GET /api/v1/users` returned 401. | Does not prove all endpoint policy. |
| Authenticated Admin/Staff runtime access | NOT TESTED | No approved live account/token was supplied. | Automated H2 test verifies ADMIN login and `/api/v1/users` 200. |
| Authenticated viewer denial | PASS (automated only) | `AuthSecurityTest` verifies IOT_VIEWER receives 403 for `/api/v1/users`. | Not a request against the persistent live database. |
| OpenAPI / Swagger | PASS (disabled as configured) | `/v3/api-docs`, `/swagger-ui.html`, `/swagger-ui/index.html` each returned 404; Compose selects `prod`. | Documentation not exposed in this runtime. |
| MySQL/Flyway connectivity | PASS | Flyway log names MySQL 8.4; backend logs successful application startup. A read-only query returned migration history: version 1 `init schema` success=1; version 2 `seed master data` success=1. | No migration or DB row was changed by the query. |
| Flyway compatibility warning | WARN | Runtime reports MySQL 8.4 is newer than Flyway's verified baseline of 8.1. | Startup and migration history succeeded; warning remains. |
| MQTT adapter connection | PASS | Backend log: connected to `tcp://mosquitto:1883`; subscribed with `reconnect=false` under site `HCM01`. | Actual adapter is enabled in the running backend. |
| Broker authentication | PASS (backend principal) | Current Compose health is healthy; authenticated QoS 0 test pub/sub succeeded twice. An intentionally invalid password was rejected. | No credential values were displayed. Device-principal authentication was not tested. |
| MQTT pub/sub and client reconnection | PASS (bounded) | Two separate authenticated subscriber/publisher rounds on `tmswms/v1/PHASE2-AUDIT/echo/check` received their matching QoS 0 payload. No retain flag was used. | Topic is outside the backend adapter's HCM01 ingestion subscriptions; no application DB row was generated. This tests new client sessions, not Paho automatic reconnect. |
| MQTT device ingestion/alerts | NOT TESTED | No RFID, GPS, heartbeat, or LWT message was published. | Those topics can write telemetry/device/alert rows. |
| MQTT filesystem permissions | PASS | Broker process user is UID/GID 1883 (`mosquitto`). Data dir mode 700; `mosquitto.db` owner/group 1883 and mode 600. Same UID can read DB, write data directory, and read password/ACL files. | No chmod/chown was run. |
| MQTT persistence | PASS (observed) | `mosquitto.db` exists; broker log records repeated “Saving in-memory database” operations to `/mosquitto/data//mosquitto.db`. | Trailing slash causes a doubled separator in log text; saves are recorded and file ownership/access are correct. |
| MQTT automatic reconnect after broker restart | NOT TESTED | Broker restart would interrupt connected clients and may trigger LWT/device status changes. | Requires operator approval for a disruption test. |
| Browser UI journeys | NOT TESTED | No browser-driven login, screen navigation, CRUD, or console session was run. | Frontend build success is not browser E2E evidence. |

## Runtime data safety

- Only the read-only Flyway history SELECT was executed against MySQL.
- MQTT probes used an isolated non-retained QoS 0 topic not consumed by the ingestion adapter.
- One intentionally invalid MQTT login was rejected; its expected denial may appear in broker logs.
- No retained MQTT message, test telemetry row, account, or service configuration was created or changed.
