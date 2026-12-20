# Architecture Decision Records (ADR)

## ADR-001: Modular Monolith with Spring Boot 3.5 & Java 25
- **Status:** Accepted
- **Context:** Single team/laptop (12 GB RAM, 4 Docker CPUs) building TMS + WMS + IoT. Existing repo already organizes `com.tmswms.*` into 10 domain packages.
- **Decision:** Keep a single deployable Spring Boot Modular Monolith, enforce boundaries using ArchUnit tests, and use internal application facades + Spring events.
- **Consequences:** Simple deployment, real ACID transactions across inventory/order operations, easy future extraction.

## ADR-002: Flyway Inside Backend as Single Source of Truth
- **Status:** Accepted
- **Context:** Repo had both empty `database/migrations/` and Flyway config pointing to `classpath:db/migration`.
- **Decision:** Place all executable migrations in `backend/src/main/resources/db/migration/V{n}__{name}.sql`. Keep `database/` strictly for documentation, optional manual seed scripts, and backup notes. Keep `spring.jpa.hibernate.ddl-auto: validate` in `dev` and `prod`.
- **Consequences:** Zero drift between schema files and running app; safe incremental upgrades without wiping `tms-wms-mysql-data`.

## ADR-003: Stateless JWT + Method-Level RBAC
- **Status:** Accepted
- **Context:** Frontend SPA + API + automated tests need stateless, role-scoped authentication.
- **Decision:** Use Spring Security with stateless JWT (HS256 via `JWT_SECRET` env var), BCrypt passwords, and `@PreAuthorize` checks at controller/service boundaries.
- **Consequences:** RBAC enforced server-side regardless of UI; horizontally scalable.

## ADR-004: Pessimistic Write Lock + DB CHECK Constraints for Inventory
- **Status:** Accepted
- **Context:** Concurrent picking/dispatching/transferring can cause negative stock or lost updates.
- **Decision:** Enforce `CHECK` constraints in MySQL 8.4, add `@Version` optimistic lock, and acquire `PESSIMISTIC_WRITE` row locks in deterministic order inside `@Transactional` inventory methods.
- **Consequences:** Strictly prevents negative stock under concurrency with predictable deadlock avoidance.

## ADR-005: Eclipse Mosquitto + Paho MQTT Client with Idempotent Ingestion
- **Status:** Accepted
- **Context:** Need lightweight, production-proven MQTT broker compatible with ESP32 devices and simulators.
- **Decision:** Deploy `eclipse-mosquitto:2` with password/ACL auth and persistence. Use `org.eclipse.paho.client.mqttv3` inside a managed Spring adapter (`iot` module) with auto-reconnect, LWT heartbeat handling, and DB-level `(device_id, message_id)` uniqueness.
- **Consequences:** Low RAM footprint, reliable delivery even across broker restarts, safe duplicate replay.

## ADR-006: React + TypeScript + Vite Frontend
- **Status:** Accepted
- **Context:** Host has Node `v24.22.3` / npm `11.19.1`; need fast SPA for operations dashboards, tables, and live tracking map.
- **Decision:** Build `frontend/` with React 19 (or 18), TypeScript, Vite, React Router, TanStack Query, Tailwind CSS, Leaflet (GPS map), and WebSocket/STOMP client.
- **Consequences:** Fast build, strong typing, lightweight Docker image served by Nginx.

## ADR-007: Preserve Existing MySQL Volume & Environment Isolation
- **Status:** Accepted
- **Context:** `tms-wms-mysql-data` Docker volume already exists and must never be dropped.
- **Decision:** All Compose changes preserve `mysql_data` external/named volume mapping. No `docker compose down -v`. Separate Spring profiles: `dev`, `test` (H2 MySQL-mode or Testcontainers), `prod`.
- **Consequences:** Safe iteration without data loss.
