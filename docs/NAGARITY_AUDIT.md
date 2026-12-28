# NAGARITY AUDIT — TMS-WMS-IoT

Updated: 2026-12-28 (Asia/Ho_Chi_Minh)  
Workspace: `E:\Projects\TMS-WMS-IoT`  
Branch: `backup-truoc-khi-sua` (HEAD `01c082d` before current uncommitted edits)

## 1. Architecture & Stack
- **Style:** Modular Monolith (`com.tmswms.*` with ArchUnit boundary enforcement)
- **Backend:** Java 25 LTS (`E:\Tools\jdk-25\jdk-25.0.2`), Spring Boot `4.0.11`, Maven `3.9.16`, Spring Security (stateless JWT + `@PreAuthorize` RBAC), Spring Data JPA, Flyway `11.14.1` (`flyway-mysql`), WebSocket/STOMP (authenticated via `StompAuthenticationInterceptor`), Eclipse Paho MQTT v3, SpringDoc OpenAPI `3.3.0`.
- **Database:** MySQL `8.4.13` (`utf8mb4`, volume `tms-wms-mysql-data` preserved untouched).
- **Broker:** Eclipse Mosquitto `2.1.4` (`allow_anonymous false`, password + ACL mounted from external volume `tms-wms-mosquitto-auth`).
- **Frontend:** React `18`, TypeScript `5.7`, Vite `6`, React Router `6`, Leaflet, Nginx proxy (`127.0.0.1:3000`).
- **IoT:** Python simulator (`iot/simulator/iot_simulator.py`), ESP32 sketches (`esp32-rfid`, `esp32-gps`, `esp32-temp` DS18B20).

## 2. Issues Identified & Resolved
| Severity | Issue | Location | Resolution | Result |
|---|---|---|---|---|
| **Critical** | `Unsupported Database: MySQL 8.4` in older running backend image | `backend/pom.xml`, Docker image | Verified `org.flywaydb:flyway-mysql:11.14.1` in `pom.xml`, rebuilt `infrastructure-backend` image | **PASS** (V1, V2, V3 applied on MySQL 8.4) |
| **Critical** | Mosquitto `ExitCode 13` / missing password file | `infrastructure/mosquitto/config/mosquitto.conf` | Volume `tms-wms-mosquitto-auth` (`1883:1883`, `0600`) updated with temperature ACL while preserving `passwd` & backup | **PASS** (healthy, auth enforced) |
| **High** | Alert code birthday-paradox collision under burst (`ALT-yyMMddHHmmss-NNN` only 900/sec) | `common/util/CodeGenerator.java` | Switched suffix to 8-char uppercase UUID hex (4.29B/sec) | **PASS** (`TmsAndIotWorkflowTest` & live burst alerts pass) |
| **High** | MQTT consumer did not run Bean Validation on incoming payloads | `iot/infrastructure/MqttIngestionAdapter.java` | Added `jakarta.validation.Validator` check before service calls; rejected invalid payloads without crashing consumer | **PASS** (verified in unit test & live broker test) |
| **High** | Missing Temperature telemetry domain/API/MQTT/UI | `iot/*`, `V3__temperature_telemetry.sql`, `frontend/src/pages/TemperaturePage.tsx` | Full end-to-end implementation with configurable thresholds (`IOT_TEMP_MIN_C`/`MAX_C`), cooldown alert dedup, UTC timestamps, STOMP push | **PASS** |
| **Medium** | `InventoryPage` did not reload bins when switching Warehouse dropdown | `frontend/src/pages/InventoryPage.tsx` | Added `useEffect` on `form.warehouseId` to reload bins | **PASS** (`npm run build`) |
| **Medium** | `react-router-dom` `6.28.1` transitively pulls `react-router` with GHSA advisories | `frontend/audit-report.json` | Documented only (major upgrade to v7 requires compatibility review; not changed blindly) | **OPEN** |
| **Low** | Physical ESP32 hardware not connected in local test environment | `iot/esp32-*` | Verified via `mosquitto_pub` real broker messages & Python simulator; DS18B20 Arduino sketch ready to flash | **BLOCKED (hardware)** |

## 3. Security Review (No Secrets Exposed)
- **JWT & Auth:** Stateless HS256 JWT; secret externalized via env (`len=64` in `.env`); BCrypt password hashing; `401` unauthenticated, `403` insufficient role.
- **STOMP WebSocket:** `StompAuthenticationInterceptor` enforces Bearer JWT on `CONNECT`, exact-topic role ACL on `SUBSCRIBE` (including `/topic/iot/temperature`), and blocks client `SEND`.
- **OpenAPI in prod:** Both `/v3/api-docs` and `/swagger-ui.html` return `404` under `prod` profile (`SWAGGER_ENABLED=false`).
- **MQTT:** `allow_anonymous false`, ACL strictly separates `tmswms_backend` (`readwrite tmswms/v1/#`) and `tmswms_device` (write-only telemetry/scan/status, read-only `cmd`).
- **Note:** `.env` holds DB/JWT secrets; MQTT credentials currently reside in container environment (`tms-wms-mosquitto` / `tms-wms-backend`). Consider adding them to local `.env` (gitignored) so future `docker compose up` stays seamless.
