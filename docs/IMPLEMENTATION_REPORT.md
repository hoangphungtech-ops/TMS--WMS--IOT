# Implementation Report — TMS-WMS-IoT

**Date:** 2026-12-20

## Changes made

- Added the Spring Boot-managed `flyway-mysql` dependency so Flyway supports MySQL 8.4.
- Added JWT-authenticated STOMP CONNECT, role-restricted exact-topic subscriptions, and rejection of client-originated STOMP SEND.
- Added STOMP and MQTT tombstone regression tests; empty retained MQTT payloads are ignored as broker tombstones.
- Mapped missing static/API resources to HTTP 404 rather than the generic 500 response.
- Disabled OpenAPI and Swagger UI by default in production.
- Removed hardcoded development-account password defaults from `application-dev.yml`; added blank seed-password environment entries to `.env.example`.
- Made Compose pass `APP_CORS_ALLOWED_ORIGINS` from environment configuration.
- Added role-filtered frontend navigation and route guards.
- Added responsive CSS breakpoints and explicit IoT-page loading and device-empty states.
- Corrected the local README Spring Boot version and development-seed guidance.
- Reworked `scripts/setup-mqtt-auth.ps1` to copy Mosquitto state only into empty named volumes, preserve source data, and enforce broker-owned permissions.

## Runtime changes and data safety

- Started Mosquitto with authenticated named volumes and confirmed the broker health check.
- Replaced only backend/frontend containers with locally derived verification images based on already-present images. No upstream image was pulled.
- Backend connected to MySQL and Mosquitto; Flyway validated two existing migrations and applied none.
- MySQL volume `tms-wms-mysql-data` was not stopped, deleted, reset, or recreated.
- Synthetic RFID/GPS rows were deleted using their exact test device/message IDs and verified absent. The synthetic retained MQTT status was cleared.
- API login probes updated only the tested accounts' `last_login_at`. No passwords or production user data were changed.

## Validation

- Backend `mvn clean verify`: **14 tests passed**, no failures/errors/skips; JAR packaging succeeded.
- Frontend `npm run build`: TypeScript and Vite production build passed.
- Runtime: four containers healthy; read-only module API checks passed; REST 401/403 controls and CORS were exercised.
- MQTT: valid/invalid authentication, ACL restriction, RFID/GPS delivery, duplicates, LWT, reconnect, and retained cleanup passed.
- STOMP: authenticated CONNECT and MQTT-triggered RFID topic push passed.
- Compose base, `full`, and `iot` profile configuration checks passed.

## Remaining blockers

- The live database accepts documented development credentials. Rotate affected credentials before production exposure; this audit deliberately did not change persisted account passwords.
- Full browser journeys, frontend CRUD, responsive viewport behavior, browser console checks, registered-device LWT alert behavior, alert-topic push, and broker-outage automatic reconnect remain untested.
- The standard multi-stage Dockerfiles were not built from their missing upstream base images. Local verification images are not a substitute for a clean, reproducible production build.
- Production TLS, per-device MQTT credentials, secret-manager deployment, backup/restore rehearsal, and Git/GitHub synchronization remain outstanding.

See [TEST_REPORT.md](./TEST_REPORT.md) for evidence and [DEPLOYMENT_GUIDE.md](./DEPLOYMENT_GUIDE.md) for the safe next steps.
