# Deployment Guide — TMS-WMS-IoT

**Audit baseline:** local Windows/Docker Compose environment, 2026-12-20.

## Production blockers

1. **Rotate persisted development-user credentials.** The current local MySQL database accepts documented development credentials. Do not expose this deployment until ADMIN and demo accounts have unique, strong passwords and the old values are rejected.
2. **Provision production secrets outside Git.** Supply a random JWT signing key of at least 32 bytes, database credentials, and broker credentials through a secret manager or protected deployment environment. Never copy real values into `.env.example`.
3. **Configure production origins and TLS.** Set `APP_CORS_ALLOWED_ORIGINS` to the actual HTTPS frontend origin. Put a TLS reverse proxy in front of the current loopback-bound HTTP services.
4. **Harden MQTT for real devices.** Use TLS and unique credentials/ACLs per device. The current local broker uses one device principal and no TLS listener.
5. **Build reproducible release images.** The upstream bases for the standard multi-stage Dockerfiles were absent locally. This audit used cached local runtime images and did not pull bases. Obtain approval before pulling/building the standard production images, then scan and record their digests.
6. **Complete browser and operations verification.** Run browser E2E/console/responsive checks, safe CRUD tests, registered-device LWT/alert tests, automatic reconnect testing, and backup/restore rehearsal.

## Local verified stack

At the end of the audit, MySQL, Mosquitto, backend, and frontend containers were healthy. The current local configuration used `.env` plus `.env.mqtt`; secret values are not included here.

Validate Compose without printing resolved secrets:

```powershell
docker compose --env-file .env --env-file .env.mqtt -f infrastructure\docker-compose.yml config -q
docker compose --env-file .env --env-file .env.mqtt -f infrastructure\docker-compose.yml --profile full config -q
docker compose --env-file .env --env-file .env.mqtt -f infrastructure\docker-compose.yml --profile iot config -q
```

Inspect health and the persistent MySQL attachment:

```powershell
docker ps
docker inspect tms-wms-mysql --format '{{range .Mounts}}{{println .Name .Destination}}{{end}}'
```

## Mosquitto auth and persistent state

- The broker uses the named volumes `tms-wms-mosquitto-auth`, `tms-wms-mosquitto-data`, and `tms-wms-mosquitto-log`.
- `scripts\setup-mqtt-auth.ps1` requires the local ignored `.env.mqtt` file and refuses to run while the broker is running. It only copies existing broker data/logs into empty named volumes and does not remove source copies.
- Stop/restart only the Mosquitto service when following that script; do not stop, remove, or recreate MySQL for MQTT maintenance.
- The auth files were verified broker-owned with mode 600. Do not add password files or generated credentials to Git.

## Safe startup and verification

After production secrets, origins, and TLS are configured:

```powershell
docker compose --env-file .env --env-file .env.mqtt -f infrastructure\docker-compose.yml --profile full up -d
docker compose --env-file .env --env-file .env.mqtt -f infrastructure\docker-compose.yml ps
```

The Compose file starts MySQL before backend, waits for MySQL/Mosquitto health before backend, and waits for backend health before frontend. Flyway applies pending migrations at backend startup; back up the database before release.

Never use `docker compose down -v`. The persistent MySQL volume is named `tms-wms-mysql-data`; preserve it across upgrades and rollback.

## Reproducible image build

The audit did **not** run the repository's full multi-stage Dockerfiles because their Maven/JDK, Node, and Nginx bases were not locally available. The currently running local verification images are derived from cached images and are not a substitute for a clean release build. Pull/build those standard images only after approval, then run Compose health checks and the test suite against the resulting image digests.

For general workflow and current blockers, see [DEVELOPMENT_STATUS.md](./DEVELOPMENT_STATUS.md).
