# Final System Readiness — TMS-WMS-IoT Phase 2

**As of:** 2026-12-22 04:40 UTC+07:00

## Overall verdict

**BUILD SUCCESS. Current local stack RUNNING/HEALTHY. Not yet fully production-ready or fully end-to-end verified.**

| Component | Status | Current evidence | Remaining limitation |
|---|---|---|---|
| Backend build/test/package | PASS | `mvn clean verify` exit 0; 14/14 tests; executable JAR packaged. | Compiler deprecation and Mockito dynamic-agent warnings remain. |
| Frontend typecheck/build | PASS | `tsc --noEmit` and Vite production build exit 0; temporary build artifacts cleaned. | No browser E2E or authenticated CRUD test. |
| Backend runtime | PASS | Health, readiness, and liveness are 200/UP; container healthy, zero restarts. | No new deployment was necessary after a successful build. |
| Frontend runtime | PASS | Root and `/healthz` GETs return 200; Nginx API proxy returns protected API 401 without credentials. | Authenticated user journeys not exercised. |
| MySQL/Flyway | PASS with warning | MySQL healthy; read-only history shows V1 and V2 success. Flyway 11.14.1 core/MySQL modules align. | Flyway warns MySQL 8.4 exceeds its verified 8.1 baseline. |
| MQTT broker | PASS (service/config) | Healthy, zero restarts; backend adapter connected and subscribed; invalid password rejected; isolated pub/sub succeeds. | Device credentials, ingestion/alerts, and automatic reconnect after broker restart remain untested. |
| MQTT persistence permissions | PASS | Running identity 1883; DB file 600/1883:1883, data directory 700; broker can read/write as required; save operations logged. | No permission repair needed; do not run chmod/chown. |
| Live role-based authorization | PARTIAL | Anonymous APIs 401; isolated integration test verifies ADMIN 200 and IOT_VIEWER 403. | No live Admin/Staff/IOT_VIEWER identity was supplied for role-by-endpoint checks. |
| OpenAPI/Swagger | PASS (disabled) | Production-profile paths return 404. | If an operator needs docs, enable only through an approved environment-specific decision. |
| Git state | BLOCKED | VCS helper reports unavailable despite a `.git` directory being present. | No Git diff/status/branch/remote inspection or Git mutation was performed. |

## Priority issue table

| Issue | Severity | Root cause/status | File / area | Fix plan | Verification |
|---|---|---|---|---|---|
| Previously reported persisted development credentials | P0 (carry-forward; not rechecked) | Prior audit accepted development credential candidates; current password state was not tested. | Persistent database user records | Obtain operator approval and rotate through a secure channel; do not change accounts or secrets without approval. | NOT TESTED in Phase 2. |
| Mosquitto ownership/mode concern | P1 (resolved in current state) | Current broker and named-volume permissions are correctly aligned to UID/GID 1883. | `tms-wms-mosquitto-data` named volume | No code/config change; preserve current owner/mode. | Runtime identity, permissions, access checks, and persistence logs pass. |
| Device-level MQTT and ingestion flows | P1 (not fully tested) | Backend principal is verified; no device-principal credential was tested and no telemetry message was sent. | Broker auth/ACL and ingestion path | Use approved synthetic device identities and cleanup/rollback plan. | Backend principal auth/pub-sub pass; device flow NOT TESTED. |
| Runtime Admin/Staff RBAC | P1 (not fully tested) | No live test identities/token supplied. Automated test covers Admin and IoT Viewer only. | Security/controller endpoints | Supply approved non-production identities through a secure mechanism; avoid account creation until approved. | Unit/integration results pass; live matrix NOT TESTED. |
| Frontend authenticated operations | P2 | Build and anonymous proxy path pass; no browser session/credential available. | Frontend and backend API boundary | Run browser E2E and CRUD with disposable data after credentials/data approval. | NOT TESTED. |
| Swagger unavailable | P2 (expected) | Production profile disables SpringDoc routes. | Production configuration | Keep disabled unless documentation exposure is explicitly approved. | 404 on all three routes. |
| MySQL 8.4 support warning | P3 | Flyway 11.14.1 warns it is verified through MySQL 8.1; migration history is successful. | Dependency-managed Flyway and runtime DB | Keep Spring Boot-managed versions aligned; evaluate later Flyway release with compatibility evidence, without disabling migrations. | Startup and history PASS; warning remains. |

## Readiness decision

The stack is stable enough for **restricted local demonstration of service health and the tested MQTT broker path**. It is **not cleared for external production exposure** until persisted development credentials are revalidated/rotated, production secrets and ingress are reviewed, and authenticated browser/RBAC and device-ingestion flows are tested.

## Approval needed before further operations

The following checks were not performed because they can change persistent data or disrupt current clients:

1. Rotate or test persistent local user credentials.
2. Create/use dedicated persistent Admin/Staff test accounts or send ingestion-topic messages that can create telemetry/alert rows.
3. Restart Mosquitto to test automatic backend reconnect; this may disconnect devices and trigger Last Will behavior.

No application source changes were required by the issues reproducible in this Phase 2 run. The four Phase 2 reports contain detailed evidence: [fix assessment](./PHASE2_FIX_REPORT.md), [build results](./PHASE2_BUILD_REPORT.md), and [runtime results](./PHASE2_RUNTIME_REPORT.md).
