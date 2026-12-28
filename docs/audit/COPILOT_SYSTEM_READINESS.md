# System Readiness — TMS-WMS-IoT

**Audit time:** 2026-12-22 04:26 UTC+07:00  
**Method:** Live read-only checks only. Source code, `.env`, credentials, database, containers, images, and volumes were not changed.

## Summary

| Hạng mục | Trạng thái | Bằng chứng | Nhận xét |
|---|---|---|---|
| Docker live stack | PASS | Four `full`-profile containers Up/Healthy, restart count 0; loopback port mappings 8080, 3000, 1883, 3306. | Local services are available. |
| Backend | PASS | Health, readiness, and liveness returned 200/UP; startup log reports `Started TmsWmsApplication`. | Backend is live and ready. |
| MySQL connection | PASS (startup evidence) | Flyway startup log identifies MySQL 8.4; backend proceeded to successful application startup. | No direct read-only database query was run in this audit. |
| Frontend | PASS | `/` and `/healthz` returned 200; local `tsc --noEmit` exited 0; production build exited 0 and transformed 1,596 modules. | Build output was directed to a unique temp directory and removed; repo `dist` was not written by the build. |
| Frontend-to-backend route | PASS (sampled) | Frontend `/api/v1/reports/dashboard` returned 401; Nginx config contains `/api/` proxy to backend. | Confirms route behavior for an anonymous request, not an authenticated workflow. |
| RBAC | NOT TESTED (full matrix) | Anonymous `/api/v1/users` and dashboard calls returned 401. No role token was used. | Only anonymous authentication enforcement was sampled. |
| OpenAPI/Swagger | PASS (disabled) | JSON and both Swagger routes returned 404 under `SPRING_PROFILES_ACTIVE: prod`. | Documentation is not available in the current runtime. |
| MQTT | PASS (process/config only) | Broker is healthy; auth and ACL files are readable; last 150 broker-log lines had no Error/Warning or ACL/auth-denial match. | No live device authentication or ingestion was tested. |
| Flyway migration state | NOT TESTED | Successful DB connection appears in Flyway log; no explicit migration/version result was found in inspected output. | MySQL 8.4 compatibility warning requires attention. |
| Git status/branch/history | BLOCKED | Version-control status tool returned “No version control system detected.” | `git status`, branch, log, and remote could not be verified; no Git operation was attempted. |
| Browser workflows | NOT TESTED | No browser UI session or browser console inspection was performed. | Login, forms, CRUD, responsive visual behavior, and client-side errors remain unverified. |

## Direct answers

- **How far is the system running?** All four `full`-profile services are healthy with no recorded restarts. Backend health/readiness/liveness and frontend HTTP health respond successfully.
- **Does the backend connect to MySQL?** Yes at startup: Flyway logs a MySQL 8.4 database connection and the application starts. A direct database query was not part of the allowed checks.
- **Does the frontend connect to the backend?** The frontend Nginx proxy is configured, and the proxied API route returns the expected anonymous 401. Authenticated end-to-end UI/API behavior was not tested.
- **Is MQTT working?** The broker is running, configured with authentication and ACLs, and the credential/ACL files are readable. This pass did not connect or publish, so ingestion/device operation is not freshly verified.
- **How much RBAC was verified?** Only anonymous rejection on two API paths (401). No authenticated roles or endpoint permission matrix were tested.
- **Is OpenAPI available?** No; `/v3/api-docs`, `/swagger-ui.html`, and `/swagger-ui/index.html` return 404 in the production-profile runtime.
- **Is there enough for a real demo?** Suitable for a **restricted local infrastructure/demo smoke check**, not a complete business-flow demo or an externally exposed production deployment. The business UI journeys, role matrix, and live MQTT flow were not tested in this pass.

## Five important follow-ups

1. **Credential exposure risk (critical carry-forward):** The prior audit recorded that persisted accounts accepted documented development credentials. No credential was tested or changed in this read-only pass; rotate them and verify old credentials fail before external exposure.
2. **RBAC coverage gap:** Test a controlled role-by-endpoint matrix with approved test identities; current evidence only covers anonymous 401 responses.
3. **Flyway/MySQL compatibility warning:** Runtime starts against MySQL 8.4, but Flyway reports verification only through MySQL 8.1. Confirm supported versions and exercise migration verification in an approved non-production environment.
4. **MQTT operational flow unverified in this pass:** Validate authentication, ACL, RFID/GPS ingestion, heartbeat/LWT, duplicate handling, and alert propagation using approved synthetic devices in a controlled test window.
5. **Production/UI proof incomplete:** Run browser journeys and a reproducible release-image build; Git metadata and remote synchronization also remain blocked until version-control tooling is available.

## Git and change scope

- Git status, current branch, recent commits, and remote could not be collected because the workspace version-control check reported no VCS.
- No checkout, reset, stash, commit, or push was attempted.
- No application source or runtime configuration was changed. This audit added only the requested report files in `docs/audit/`.

Related reports: [Live stack](./COPILOT_LIVE_STACK_REPORT.md), [RBAC/OpenAPI](./COPILOT_RBAC_OPENAPI_REPORT.md), and [MQTT/Flyway](./COPILOT_MQTT_FLYWAY_REPORT.md).
