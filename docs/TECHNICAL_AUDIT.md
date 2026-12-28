# Technical Audit — TMS-WMS-IoT

**Audit date:** 2026-12-20  
**Scope:** Current local source, automated tests, running Compose services, read-only API probes, MQTT/STOMP probes, and deployment configuration. Secret values are intentionally omitted.

## Executive status

| Area | Status | Evidence |
|---|---|---|
| Java / backend compilation and tests | PASS | Java 25 `mvn clean verify`, 14/14 tests, package succeeded. |
| Frontend typecheck/build | PASS | `npm run build` passed. |
| MySQL and Flyway runtime | PASS | Healthy MySQL 8.4, 25 tables, 2 successful migrations; schema is up to date. |
| REST API and representative RBAC | PASS (sampled) | ADMIN reads succeeded; anonymous access returned 401; IOT_VIEWER to users returned 403. |
| MQTT broker and ingestion | PASS (bounded probes) | Authentication/ACL, RFID/GPS, duplicates, reconnect, LWT, and test cleanup verified. |
| STOMP / WebSocket | PASS (bounded probe) | JWT CONNECT and MQTT-triggered RFID push verified for an allowed topic. |
| Frontend browser UX | NOT TESTED | No browser automation/console session was available; build and API wiring were checked. |
| Production security | FAIL | Persisted accounts accepted documented development credentials. Rotate before exposure. |
| Full source Docker build | NOT TESTED | Upstream base images were absent locally; they were not pulled. |
| Git/GitHub state | BLOCKED | Version-control tool detected no VCS; branch/remote/history could not be inspected. |

## Findings and remediation

### Backend and database

- `backend/pom.xml` targets Java 25 and Spring Boot 4.0.11. The MySQL Flyway database module was missing and has been added as `org.flywaydb:flyway-mysql`, managed by the Spring Boot BOM.
- The final runtime startup connected to MySQL 8.4, validated both migrations, and reported no migration necessary. No schema migration was applied during this audit.
- `tms-wms-mysql-data` remained attached to `/var/lib/mysql`; it was never removed, reset, or recreated.
- H2-based workflow tests passed. Live MySQL startup and schema validation independently passed, but not every workflow was executed against production data.

### Authentication, authorization, and information exposure

- JWT uses HMAC signing and rejects keys shorter than 32 bytes. BCrypt is the configured password encoder.
- REST endpoints require authentication by default and controllers apply method-level role checks. Runtime coverage was sampled, not exhaustively tested for every endpoint/role pair.
- The frontend now filters navigation and guards routes using role sets aligned to the page read APIs.
- STOMP now requires a JWT on CONNECT, enforces an exact destination-to-role allowlist on SUBSCRIBE, and rejects client SEND. Runtime RFID topic delivery succeeded.
- Production profile now disables Swagger UI and OpenAPI by default. Requests to those paths return 404, and missing resources now map to 404 instead of being logged as unexpected 500 errors.
- **Critical:** the live database accepted the documented development ADMIN and demo-user passwords. The defaults were removed from development configuration, but changing persistent user credentials was intentionally not attempted. Production exposure is blocked until credentials are rotated.
- JWT storage in `localStorage` increases impact from XSS. No browser security-header/CSP review was completed.
- `.env` and `.env.*` are ignored, with `.env.example` explicitly retained. Git is unavailable, so tracked-secret status could not be proven.

### Input, SQL, and CORS

- Reviewed repository queries use parameterized JPA/derived query paths; no raw native SQL execution was found in the searched source.
- Request DTOs contain validation constraints and controllers use `@Valid` in the reviewed paths. Exhaustive malformed-input fuzzing was not performed.
- Compose now passes `APP_CORS_ALLOWED_ORIGINS` from configuration rather than hardcoding it. Local frontend preflight returned 200 and an unconfigured origin returned 403.
- Production must set the real frontend origin and HTTPS ingress; current Compose binds published ports to localhost.

### MQTT and WebSocket

- Broker requires authentication and ACLs. Backend and device principals are distinct; device publishing to the backend-only health topic was denied.
- Runtime synthetic RFID/GPS messages were processed once and duplicates were recognized. Synthetic telemetry rows were removed by exact device/message identifiers and the verification count returned zero.
- A synthetic retained LWT was observed by an authenticated subscriber. The corresponding retained audit state was cleared.
- Empty MQTT tombstones are now ignored at debug level rather than reported as JSON processing errors.
- Runtime STOMP authenticated CONNECT and MQTT-triggered RFID push were verified. No frontend STOMP client was found.
- Registered-device heartbeat updates, real alert persistence from LWT, alerts-topic push, and automatic backend reconnect under broker outage remain untested.
- Device credentials are shared under one principal and there is no broker TLS listener in the local configuration. These are production risks.

### Frontend

- API calls are same-origin and use the backend JWT API. Read-only calls backing all main screens returned 200 for ADMIN.
- Role-based nav/route guards, responsive breakpoints, and explicit IoT loading/empty states were added. TypeScript/Vite production build passed.
- Screens were not driven in a browser. Loading/error/empty state appearance, forms, CRUD writes, responsive behavior at real viewports, and console output remain unverified.

### Docker and repository

- All four local services were healthy with zero restarts at final check. Compose base, `full`, and `iot` profiles validated.
- MySQL persistence is healthy and untouched. Mosquitto state was copied to protected named volumes; original host data/log copies were preserved.
- Local backend/frontend verification images were derived from already-cached runtime images. The standard multi-stage Dockerfiles were not built because their upstream bases were not present; no image pulls were performed.
- README's local Spring Boot version was stale and corrected. Git/GitHub state and remote README conflict are not independently verifiable because no VCS was detected.

## Batch 7

The previous local development-status document described Batch 7 as “Integration & Quality,” but no original task specification or usable Git history was available to confirm intended acceptance criteria. Related integration/quality work exists in tests, migrations, runtime API checks, and health validation; completeness cannot be certified without the original scope. No additional missing Batch 7 file was identified.

See [DEVELOPMENT_STATUS.md](./DEVELOPMENT_STATUS.md) for status classification and [DEPLOYMENT_GUIDE.md](./DEPLOYMENT_GUIDE.md) for blockers and safe next steps.
