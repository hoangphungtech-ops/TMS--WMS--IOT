# Test Report — TMS-WMS-IoT

**Date:** 2026-12-20  
**Build JDK:** Java 25.0.2  
**Runtime JDK:** Java 25 in the backend container

## Automated checks

| Check | Result | Evidence |
|---|---|---|
| Backend clean verify | PASS | `mvn clean verify`: 14 tests, 0 failures, 0 errors, 0 skipped. |
| Backend packaging | PASS | Spring Boot JAR produced during `verify`. |
| Focused missing-resource test | PASS | `GlobalExceptionHandlerTest`: 1 test passed. |
| Frontend typecheck/build | PASS | `npm run build`; TypeScript check passed and Vite emitted production assets. |
| Compose base profile | PASS | `docker compose ... config -q`. |
| Compose `full` profile | PASS | `docker compose ... --profile full config -q`. |
| Compose `iot` profile | PASS | `docker compose ... --profile iot config -q`. |

## Runtime checks

- Backend, frontend, Mosquitto, and MySQL were healthy with zero restarts at final inspection.
- Backend connected to MySQL 8.4; Flyway validated 2 successful migrations; database had 25 tables and required no migration.
- MySQL application-user query succeeded; persistent volume `tms-wms-mysql-data` remained mounted.
- Public health returned 200; anonymous protected endpoints returned 401.
- ADMIN JWT login succeeded; representative module GET APIs returned 200; `IOT_VIEWER` access to `/api/v1/users` returned 403.
- Configured frontend CORS preflight returned 200; an unconfigured origin returned 403.
- Production `/v3/api-docs` and `/swagger-ui/index.html` returned 404.

## MQTT and STOMP probes

- Correct device credentials connected; invalid credentials were rejected.
- Device ACL allowed configured device publish topics and denied the backend-only health topic.
- Synthetic RFID and GPS messages were ingested; repeating each message ID produced `DUPLICATE`.
- A synthetic MQTT Last Will was observed by an authenticated subscriber; a reconnect with device credentials succeeded.
- Runtime STOMP JWT CONNECT, RFID subscription, and an MQTT-triggered RFID WebSocket push succeeded.
- An empty retained-message tombstone was published after the fix and caused no backend processing error.
- Exact synthetic RFID/GPS test rows and retained status were cleaned; final row count for the unique identifiers was zero.
- The live probe used an unregistered synthetic device; registered-device heartbeat persistence and LWT alert creation remain untested live.

## Tests not performed

- Browser-driven screen flows, browser console review, responsive viewport checks, and all CRUD/form submissions.
- Exhaustive endpoint-by-role matrix testing; RBAC was sampled and statically reviewed.
- Registered device heartbeat changes and MQTT-originated alert persistence/alerts-topic WebSocket delivery.
- Automatic backend MQTT reconnect during a broker outage.
- CVE scan, upstream multi-stage Dockerfile builds, and database backup/restore rehearsal.

## Data notes

- No Flyway migration was applied because the schema was already up to date.
- The MySQL data volume was not reset or deleted.
- Authentication probes updated `last_login_at` for the tested ADMIN and viewer accounts; no passwords were changed.
- Runtime login succeeded with documented development candidates. Treat persisted development credentials as a critical production blocker; values are omitted here.
