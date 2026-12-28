# Phase 2 Build Report — TMS-WMS-IoT

**Build time:** 2026-12-22 04:36–04:38 UTC+07:00

| Check | Status | Evidence | Notes |
|---|---|---|---|
| Backend clean verify | PASS | `mvn clean verify`, exit code 0; Maven 3.9.16, Java 25.0.2. | Compiled 102 production and 7 test Java files. |
| Backend tests | PASS | 14 tests; 0 failures, 0 errors, 0 skipped. | Includes AuthSecurityTest (3), STOMP interceptor (4), MQTT adapter (1), WMS/TMS workflow, exception handler, and architecture tests. |
| Backend package | PASS | Spring Boot JAR packaged and repackaged successfully at `backend/target/tms-wms-backend-1.0.0-SNAPSHOT.jar`. | The live container was not recreated from this artifact. |
| Frontend TypeScript | PASS | `npm run build` runs `tsc --noEmit` first and exited 0. | Used project-local compiler from the frontend directory. |
| Frontend production build | PASS | `npm run build -- --outDir <unique temp path>` exited 0; Vite transformed 1,596 modules and emitted HTML/CSS/JS. | Output was outside the repository and removed after verification to avoid overwriting `frontend/dist`. |
| Flyway dependency alignment | PASS | Verified JAR contains `flyway-core-11.14.1.jar` and `flyway-mysql-11.14.1.jar`. | Both are managed by Spring Boot 4.0.11; no explicit version override was introduced. |

## Build warnings

- Compiler reports deprecated API usage in `ApiException.java` and `AuthSecurityTest.java`.
- Mockito/Byte Buddy emits a dynamic Java-agent warning under JDK 25.
- Test profile logs that SpringDoc endpoints are enabled by default. The active Compose profile is `prod`, where OpenAPI/Swagger is disabled.
- Runtime Flyway logs a MySQL 8.4 compatibility warning (latest verified version stated by the log: MySQL 8.1). This did not fail application startup or migration history.

## Changed files

No production source, build manifest, Compose file, or runtime configuration was changed during Phase 2. The only authored files are the four requested Phase 2 reports under `docs/audit/`.
