# Development Status — TMS-WMS-IoT

Updated: 2026-12-20  
Assessment: implementation is operational in the local Compose environment, but **not production-ready** until the credential and deployment blockers below are resolved.

## 1. Verified Features

| Area | Status | Evidence |
|---|---|---|
| Java 25 / Spring Boot backend | PASS | `mvn clean verify` completed on Java 25. |
| WMS and TMS workflows | PASS (automated tests) | WMS/TMS workflow tests passed; live read-only API endpoints returned 200. |
| JWT and REST authorization | PASS (sampled) | Login and `/auth/me` succeeded; anonymous requests returned 401; `IOT_VIEWER` access to `/api/v1/users` returned 403. |
| Dashboard and module APIs | PASS (read-only sample) | Dashboard, warehouses, products, inventory balances, shipments, trips, vehicles, drivers, tracking, IoT, and alerts reads returned 200 for ADMIN. |
| Flyway / MySQL 8.4 | PASS | Runtime validated 2 successful migrations, 25 schema tables, and reported schema up to date. |
| MQTT ingestion | PASS (bounded probe) | Authenticated RFID/GPS messages were processed; duplicate message IDs were rejected as duplicates. Audit rows were removed afterward. |
| STOMP security and RFID push | PASS (bounded probe) | JWT CONNECT and an authorized RFID topic subscription received a live MQTT-triggered push. |
| Frontend build and role gating | PASS (build) | TypeScript and Vite production build pass; navigation and routes now enforce role visibility locally. |

## 2. Test Results

- Backend: `mvn clean verify` — **14 tests, 0 failures, 0 errors, 0 skipped**; JAR packaging succeeded.
- Frontend: `npm run build` — TypeScript check and Vite production build succeeded.
- Docker Compose configuration: base, `full`, and `iot` profiles validated.
- Static MQTT, REST security, and STOMP checks are supplemented by the runtime probes in [TEST_REPORT.md](./TEST_REPORT.md).
- Browser-based screen journeys, browser console review, all CRUD operations, and responsive viewport screenshots were **not tested**.

## 3. Runtime Results

- Backend, frontend, Mosquitto, and MySQL containers are running and healthy with zero restarts at final check.
- `/actuator/health`: 200; unauthenticated protected API: 401.
- Production OpenAPI and Swagger routes: 404 after disabling them by default.
- MySQL volume `tms-wms-mysql-data` remains mounted. No database volume was deleted, reset, or recreated.
- Runtime database logins used documented development candidates; login tests updated account `last_login_at` values. No password was changed.
- The Docker backend/frontend verification images were derived from already-present local runtime images. The repository's full multi-stage Dockerfiles were **not** rebuilt from their upstream base images.

## 4. Security Review

| Control | Status | Finding |
|---|---|---|
| JWT signing key | PASS (configuration) | Runtime key is configured and at least 32 bytes; its value is not recorded here. |
| Password hashing | PASS (source) | Identity service uses BCrypt. |
| REST RBAC | PASS (sampled) | Method-level role checks exist; anonymous and insufficient-role responses were verified on representative endpoints. |
| STOMP | PASS (focused) | CONNECT requires a valid bearer JWT; subscriptions use an exact destination/role allowlist; client SEND is rejected. |
| CORS | PASS (local configuration) | Configured frontend origin preflight returned 200; an unconfigured origin returned 403. Production origin must be set explicitly. |
| SQL injection | PASS (static review only) | No raw SQL execution was found in the reviewed service paths; repository queries use JPA parameters/derived queries. |
| Development credentials | **FAIL — critical** | Existing database accounts accepted documented development passwords. Source defaults were removed, but persisted accounts were not changed. Rotate credentials before exposing this deployment. |
| Browser token storage | RISK | Frontend stores JWT in `localStorage`; XSS prevention and a production CSP remain required. |
| MQTT identity | RISK | Device authentication and topic ACLs work, but all devices share one MQTT principal rather than per-device credentials. |
| Secret tracking | PARTIAL | `.gitignore` excludes `.env`, `.env.*`, Mosquitto data/logs and password files; VCS is unavailable, so already-tracked secret files could not be ruled out. |

No secret values are included in this report.

## 5. MQTT Validation

- Mosquitto is healthy with anonymous access disabled, password authentication enabled, and separate backend/device ACLs.
- Valid device credentials can publish to permitted RFID/GPS/status topics; invalid credentials are rejected; device credentials cannot publish to the backend-only health topic.
- Runtime tests verified RFID and GPS processing, duplicate suppression, reconnect, Last Will delivery, and MQTT-triggered RFID STOMP push.
- Test messages used synthetic identifiers. Exact test telemetry rows and the retained test status were removed; cleanup query returned zero remaining test rows.
- Registered-device heartbeat state transitions, alert persistence from a real registered-device LWT, and alert-topic STOMP delivery are **not tested live**. Workflow tests cover offline alert creation.
- Mosquitto auth, data, and log volumes are named volumes with broker-readable file permissions. Original host data/log copies were preserved.

## 6. Docker Readiness

- Compose configuration and all four running container health checks pass.
- MySQL uses persistent volume `tms-wms-mysql-data`; health check passes; no volume reset occurred.
- Mosquitto and backend dependency health checks are configured; frontend depends on backend health; services use `unless-stopped`.
- Host ports bind to loopback. This is safe for the local audit setup but is not a public production ingress design.
- Full source Docker builds remain **NOT TESTED** because the Maven/JDK, Node, and Nginx upstream base-image tags were not available locally. No upstream images were pulled. Local verification images were built from cached images.
- TLS termination, production network exposure, secret-manager integration, and backup/restore drills remain incomplete.

## 7. Missing Features / Validation

- Browser-based login and screen flows, console errors, role-specific UI checks, form validation, and CRUD writes were not exercised.
- No frontend STOMP client was found. The backend push channel works in a manual STOMP client probe, but the UI does not consume it.
- Registered-device heartbeat/LWT database transitions and MQTT-originated alert persistence were not tested live.
- Per-device MQTT credentials, broker TLS, production ingress/TLS, and a production backup/restore rehearsal are still required.
- A CVE scan and full upstream Dockerfile image build were not part of this verification.

## 8. Batch 7 Investigation

- The previous version of this status document described Batch 7 as **“Integration & Quality”** and marked it DONE.
- No original Batch 7 task specification or usable Git history was available in this audit, so the intended scope cannot be independently established and must not be inferred.
- Related implementation exists: Flyway V1/V2, live MySQL schema validation, security/workflow/architecture tests, and runtime API checks. This demonstrates partial evidence of integration/quality work, not proof that every original Batch 7 acceptance criterion was met.
- No specifically missing Batch 7 source file was identified. A previous real gap—missing `flyway-mysql`—was fixed and reverified.

## 9. Git Status

- **BLOCKED:** the version-control tool reported no version-control system detected. Branch, remote, history, tracked-file status, and remote README conflict could not be independently inspected.
- No commit, push, reset, clean, or direct Git operation was performed.
- The local README's stale Spring Boot version was corrected. No claim is made about synchronization with GitHub.

## 10. Production Deployment Checklist

- [ ] Rotate the persisted development ADMIN and demo-user credentials; verify the old credentials no longer work.
- [ ] Keep demo seeding disabled in production and remove development credentials from all production configuration.
- [ ] Use a managed secret store for JWT, database, and broker credentials; confirm `.env*` files are not tracked.
- [ ] Configure the real frontend origin in `APP_CORS_ALLOWED_ORIGINS`; terminate HTTPS at a production reverse proxy.
- [ ] Enable broker TLS and provision unique per-device credentials/ACLs before connecting real devices.
- [ ] Build and scan the standard backend/frontend Dockerfiles after approval to pull their missing upstream base images.
- [ ] Run browser E2E tests for all screens, permissions, loading/error/empty states, responsive viewports, and safe CRUD test data.
- [ ] Validate registered-device heartbeat/LWT alerts, alert STOMP delivery, and backend MQTT reconnect behavior.
- [ ] Rehearse database backup and restore. Preserve `tms-wms-mysql-data`; never use `docker compose down -v`.
- [ ] Recheck Git status and remote synchronization once Git tooling is available; do not push without approval.

See [TECHNICAL_AUDIT.md](./TECHNICAL_AUDIT.md), [TEST_REPORT.md](./TEST_REPORT.md), [API_TEST_RESULTS.md](./API_TEST_RESULTS.md), [IMPLEMENTATION_REPORT.md](./IMPLEMENTATION_REPORT.md), and [DEPLOYMENT_GUIDE.md](./DEPLOYMENT_GUIDE.md).
