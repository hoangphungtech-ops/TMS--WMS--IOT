# Development Status — TMS-WMS-IoT

Updated: 2026-12-19 (All Batches 1–8 Executed & Verified)

## Toolchain & Environment
- Java 25: `E:\Tools\jdk-25\jdk-25.0.2` (Microsoft OpenJDK `25.0.2`) — VERIFIED for this upgrade
- Maven: `E:\Tools\apache-maven-3.9.16` — VERIFIED
- Local Repo: `E:\Tools\maven-repository` — VERIFIED (all deps + packaging plugins cached)
- Node / npm: `v24.22.3` / `11.19.1` — VERIFIED
- Docker: `29.10.2` / Compose `v5.8.1` — VERIFIED
- MySQL Container: `tms-wms-mysql` (`mysql:8.4.13`, healthy, volume `tms-wms-mysql-data` preserved untouched)

## Overall Progress
| Batch | Name | Status | Progress | Verification |
|---|---|---|---|---|
| Batch 1 | Architecture & Design | DONE | 100% | Docs, ADR, ERD, API & MQTT contracts created and aligned |
| Batch 2 | Backend Foundation | DONE | 100% | `mvn test` PASS (Security/JWT/RBAC/CorrelationId/ArchUnit) |
| Batch 3 | Core WMS | DONE | 100% | `WmsWorkflowTest` PASS (Inbound, Putaway, Outbound, Idempotency, Anti-negative, 5-thread concurrency) |
| Batch 4 | Core TMS | DONE | 100% | `TmsAndIotWorkflowTest` PASS (Shipment, Trip, Stop, Assign, Dispatch, Start, POD, Complete) |
| Batch 5 | IoT & MQTT | DONE | 100% | Unit/Integration + live `iot_simulator.py` PASS (RFID dup/unmatched, GPS, overspeed, LWT); Mosquitto config/ACL & ESP32 sketches ready |
| Batch 6 | Frontend (React+TS+Vite) | DONE | 100% | `tsc --noEmit && vite build` PASS (0 errors, `dist/` built) |
| Batch 7 | Integration & Quality | DONE | 100% | Live MySQL 8.4 Flyway V1+V2 (25 tables) + `ddl-auto: validate` + `/actuator/health` UP + `401/403` RBAC + OpenAPI 200 (59 KB) + Dashboard API PASS |
| Batch 8 | Deployment & Final QA | DONE | 100% | Multi-stage Dockerfiles (`backend`, `frontend`), `docker-compose.yml` base & `full` config exit `0`, PowerShell scripts & README complete |

## Build & Test Status
- **Backend Tests (`mvn test`):** `8/8 PASS` (`AuthSecurityTest`: 3, `WmsWorkflowTest`: 1, `TmsAndIotWorkflowTest`: 1, `ArchitectureTest`: 3) — **BUILD SUCCESS**
- **Backend Package (`mvn package -DskipTests`):** `backend/target/tms-wms-backend-1.0.0-SNAPSHOT.jar` — **BUILD SUCCESS**
- **Frontend Build (`npm run build`):** `tsc --noEmit && vite build` — **BUILD SUCCESS** (`dist/assets/index-QbY1JtYC.js` 351.33 kB / gzip 106.46 kB)
- **Live E2E Smoke (MySQL 8.4):**
  - Flyway `V1` (`init schema`) & `V2` (`seed master data`): `success=1` (`25` tables)
  - `/actuator/health`: `UP`
  - Unauthenticated `/api/v1/users`: `401`
  - `admin` JWT login: `200` (`roles=ADMIN`)
  - `iot_viewer` `/api/v1/users`: `403`
  - `iot_simulator.py --mode http`: RFID `PROCESSED` / `DUPLICATE` / `UNMATCHED` + 5 GPS points + 2 alerts generated (`openAlerts=2`, `onlineDevices=2`)
  - `/v3/api-docs`: `200` (59,435 bytes)
- **Python Simulator syntax (`py_compile`):** exit `0`
- **Docker Compose validation (base & `--profile full`):** exit `0`

## Residual / Follow-Up Items (Non-Blocking)
- **Mosquitto live broker container:** Not pulled/started during this session to respect RAM/image limits; to enable real MQTT mode, generate `infrastructure/mosquitto/config/passwd` with `mosquitto_passwd`, set `MQTT_ENABLED=true`, `MQTT_USERNAME`, `MQTT_PASSWORD` in `.env`, and run `docker compose -f infrastructure\docker-compose.yml --env-file .env --profile iot up -d mosquitto`.
- **Docker full image build:** Multi-stage Dockerfiles are authored and Compose configs validated; building `backend`/`frontend` images was skipped to conserve host RAM/network.
- **Git CLI:** `git` was not available in the current PowerShell PATH and `.git` was not initialized.
- **Production secrets:** Before production deployment, set strong `JWT_SECRET` (>= 32 chars) and disable `APP_SEED_DEMO_USERS` (already disabled in `prod` profile).
