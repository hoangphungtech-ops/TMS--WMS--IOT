# NAGARITY TEST REPORT — TMS-WMS-IoT

Updated: 2026-12-28 (Asia/Ho_Chi_Minh)  
All results below come from actual command execution in `E:\Projects\TMS-WMS-IoT` (zero fabricated data).

## 1. Automated Build & Test Summary
| Check | Command | Result | Evidence |
|---|---|---|---|
| Backend Maven Tests | `mvn -o test` (`E:\Tools\jdk-25\jdk-25.0.2`, `E:\Tools\maven-repository`) | **PASS** | `Tests run: 15, Failures: 0, Errors: 0, Skipped: 0` (`GlobalExceptionHandlerTest` 1, `StompAuthenticationInterceptorTest` 4, `MqttIngestionAdapterTest` 1, `TemperatureWorkflowTest` 1, `AuthSecurityTest` 3, `TmsAndIotWorkflowTest` 1, `WmsWorkflowTest` 1, `ArchitectureTest` 3) |
| Frontend TypeScript + Vite Build | `cd frontend && npm run build` | **PASS** | `tsc --noEmit && vite build` exit `0` (`dist/assets/index-B4fBHM-I.js` 360.95 kB / gzip 108.92 kB) |
| Backend Docker Build | `docker compose ... build backend` | **PASS** | `infrastructure-backend:latest` built cleanly |
| Frontend Docker Build | `docker compose ... build frontend` | **PASS** | `infrastructure-frontend:latest` built cleanly |
| Docker Compose Config | `docker compose ... --profile full config --quiet` | **PASS** | Exit `0` |
| Python Simulator Syntax | `python -m py_compile iot/simulator/iot_simulator.py` | **PASS** | Exit `0` |
| Git Whitespace Check | `git diff --check` | **PASS** | Exit `0` |

## 2. Live Container & Endpoint Verification
| Service | Status | Port | Evidence |
|---|---|---|---|
| `tms-wms-mysql` | **PASS (healthy)** | `127.0.0.1:3306` | MySQL `8.4.13`, volume `tms-wms-mysql-data` preserved untouched |
| `tms-wms-mosquitto` | **PASS (healthy)** | `127.0.0.1:1883` | `eclipse-mosquitto:2` (`2.1.4`), auth + updated ACL volume |
| `tms-wms-backend` | **PASS (healthy)** | `127.0.0.1:8080` | Spring Boot `4.0.11`, Flyway `V1/V2/V3` `success=1`, `/actuator/health` = `{"groups":["liveness","readiness"],"status":"UP"}` |
| `tms-wms-frontend` | **PASS (healthy)** | `127.0.0.1:3000` | Nginx SPA `HTTP 200` on `/` & `/temperature`, `/actuator/health` proxy = `UP` |

## 3. Live MQTT → Spring Boot → MySQL 8.4 → Alert Verification
Published via real `mosquitto_pub` inside `tms-wms-mosquitto` (authenticated, QoS 1):
| Scenario | Topic / Payload | Backend Log | MySQL Result | Status |
|---|---|---|---|---|
| Normal Temperature | `tmswms/v1/HCM01/temperature/esp32-temp-01/telemetry` (`5.25°C`) | `MQTT TEMP -> PROCESSED` | Row saved (`out_of_range=0`, thresholds `2.00..8.00`) | **PASS** |
| Duplicate Temperature | Replayed same `messageId` | `MQTT TEMP -> DUPLICATE` | No duplicate row inserted | **PASS** |
| Out-of-Range `10.00°C` | `10.00°C` (`> 8.00°C`) | `MQTT TEMP -> OUT_OF_RANGE` | Row saved (`out_of_range=1`) + alert `ALT-261228110804-F1176885` (`CRITICAL`) | **PASS** |
| Repeated Out-of-Range `10.40°C` | `10.40°C` within 300s cooldown | `MQTT TEMP -> OUT_OF_RANGE` | Row saved (`out_of_range=1`), **total demo temp alerts = 1** (deduplicated) | **PASS** |
| Invalid Payload | Missing `deviceId` | `Rejected invalid MQTT payload: deviceId must not be blank` | Rejected; consumer remained alive | **PASS** |
| Valid RFID Scan | `TAG-SKU-1001` | `MQTT RFID -> PROCESSED` | Matched SKU `SKU-1001` | **PASS** |
| Unknown RFID Scan | `TAG-DEMO-UNKNOWN-*` | `MQTT RFID -> UNMATCHED` | Alert `ALT-261228110807-AA51E5FD` (`WARNING`) | **PASS** |
| GPS Inside → Outside + Overspeed | `30 km/h` (inside) → `92 km/h` (outside) | `MQTT GPS -> PROCESSED` | Alerts `GEOFENCE_BREACH` (`ALT-261228110808-7D4A5BEB`) + `OVERSPEED` (`ALT-261228110808-D5E9B374`) | **PASS** |
| Mosquitto Restart Recovery | `docker restart tms-wms-mosquitto` → publish `4.60°C` | `connection lost` → `subscribed (reconnect=true)` (1.35s) → `PROCESSED` | Row `demo-temp-recover-*` (`4.60°C`, `out_of_range=0`) saved | **PASS** |

## 4. Not Tested / Blocked Items
- **Interactive Browser Screenshot / Live STOMP UI capture:** **NOT TESTED** (no browser automation tool attached in this terminal run; `/temperature` SPA HTTP 200 and `stomp.ts` build verified).
- **Physical ESP32 Hardware (DS18B20 / RC522 / NEO-6M):** **BLOCKED** (hardware not attached; firmware sketches prepared in `iot/esp32-*`).
- **Git Commit / Push:** **NOT EXECUTED** (awaiting user review/approval per safety rules).
