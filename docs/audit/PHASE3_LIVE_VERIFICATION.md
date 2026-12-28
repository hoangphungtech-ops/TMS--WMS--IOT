# Phase 3 Live Verification — TMS-WMS-IoT

**Verification time:** 2026-12-22 05:03–05:04 UTC+07:00  
**Scope:** Live GETs, broker and source inspection, read-only Git commands, plus isolated non-retained MQTT test traffic. No broker/backend restart, production-account login, telemetry/alert/order write, device command, or active ACL change was performed. After approval, identical source and live-volume ACL backups were created; the helper container used for the volume backup remains exited and was not deleted.

## RBAC and authentication

Roles present in source include `ADMIN`, `WAREHOUSE_MANAGER`, `WAREHOUSE_STAFF`, `DISPATCHER`, `DRIVER`, and `IOT_VIEWER`. Controller annotations apply role checks; `UserController` is ADMIN-only. Frontend routes/navigation also filter by role, but this is not server-side authorization proof.

| Role / identity | Status | Evidence | Limitation |
|---|---|---|---|
| Anonymous | PASS | GET requests to protected API groups returned 401: users, warehouses, inventory balances, shipments, vehicles, IoT devices, alerts, vehicle tracking, and dashboard. | Confirms the sampled endpoints reject missing authentication. |
| ADMIN, live runtime | BLOCKED | No approved live test account/token was supplied. | No login was attempted; no persistent user metadata changed. |
| WAREHOUSE_STAFF, live runtime | BLOCKED | No approved live test account/token was supplied. | No test account was created. |
| Other authenticated roles, live runtime | BLOCKED | No approved live test account/token was supplied. | No authenticated endpoint-by-role matrix can be claimed. |
| Automated authorization test | PASS (isolated H2) | Existing `AuthSecurityTest` passed in the Phase 2 `mvn clean verify`: ADMIN login/user-list read succeeds, IOT_VIEWER user-list access returns 403, unauthenticated user-list access returns 401. | Test users are created in an isolated test database, not the running MySQL database. |
| JWT/source flow | PASS (source/test) | `SecurityConfig` installs the JWT filter and enables method security; automated login test issues and uses JWTs. | Live JWT issuance and expiry/invalid-token behavior were not exercised with a live account. |

## GET endpoint results

| Endpoint | Status |
|---|---|
| `GET /api/v1/users` | 401 |
| `GET /api/v1/warehouses` | 401 |
| `GET /api/v1/inventory/balances` | 401 |
| `GET /api/v1/shipments` | 401 |
| `GET /api/v1/vehicles` | 401 |
| `GET /api/v1/iot/devices` | 401 |
| `GET /api/v1/alerts` | 401 |
| `GET /api/v1/tracking/vehicles/latest` | 401 |
| `GET /api/v1/reports/dashboard` | 401 |

## OpenAPI and controller comparison

| Check | Status | Evidence |
|---|---|---|
| `GET /v3/api-docs` | PASS (disabled as configured) | HTTP 404. Compose runs the `prod` profile. |
| `GET /swagger-ui.html` | PASS (disabled as configured) | HTTP 404. |
| `GET /swagger-ui/index.html` | PASS (disabled as configured) | HTTP 404. |
| Documentation/controller parity | BLOCKED | OpenAPI JSON is unavailable in this production-profile runtime, so documented paths cannot be compared to the controller mappings. Static controller mappings exist in source for identity, WMS/inventory, fleet, TMS, IoT, tracking, reports, and audit. No configuration was changed to expose docs. |

## MQTT live verification

| Check | Status | Evidence | Notes |
|---|---|---|---|
| Broker availability | PASS | Mosquitto is running/healthy, restart count 0, listener bound to loopback port 1883. | Broker was not restarted. |
| Broker/device authentication | PASS | A test client authenticated using the configured device principal; Phase 2 also verified rejection of an invalid password. | No credential values are recorded. |
| Device permitted publish | PASS | Device principal published two QoS 0, non-retained messages to a unique `PHASE3-AUDIT` RFID test topic; backend-principal test subscribers received the exact payloads. | The site is not the backend adapter's configured `HCM01` subscription, so this did not create telemetry or alerts. |
| Manual client reconnect | PASS | The test client disconnected and reconnected to the still-running broker, then completed the second publish/subscriber round. | This is a client reconnect test, not automatic backend reconnect after broker loss. |
| Device subscription/read boundary | PASS (bounded delivery check) | Device received SUBACK code 0 for the write-only test filter, but did not receive a backend-published non-retained test message on that filter. | Subscription acknowledgement is granted; no read payload was delivered in the bounded probe. |
| Broker/data file permissions | PASS | Mosquitto process is UID/GID 1883; auth/data dirs are 700; password, ACL, and `mosquitto.db` files are owned by 1883:1883 with mode 600. UID 1883 can read the files and write the data directory. | Source and live named-volume ACL contents match. No chmod/chown was performed. |
| Persistence | PASS | Broker log records repeated saves to `/mosquitto/data//mosquitto.db`; the file exists and is readable/writable by the broker identity. | The doubled slash is log path formatting from the trailing slash in `persistence_location`; no save failure was observed. |
| Backend automatic reconnect | NOT TESTED | Source enables Paho `automaticReconnect` and resubscribes in `connectComplete`; current runtime logs confirm initial connect and HCM01 subscriptions. | Broker restart is explicitly not approved and was not attempted. |
| Production telemetry/alerts | NOT TESTED | No RFID/GPS/heartbeat/LWT message was sent to the configured production site or ingestion topic. | No database telemetry or alert rows were created. |
| Device command delivery | NOT TESTED | No message was sent to any `/cmd` topic. | Real-device control is explicitly out of scope. |

## MQTT command ACL verification

An earlier file rendering appeared to show `write` for the device command topic. Direct PowerShell reads, `git show HEAD`, and a fresh read of the live named-volume ACL all show the same current rule:

```text
user tmswms_device
topic read tmswms/v1/+/devices/+/cmd
```

The API/MQTT contract documents this route as **Backend → Device**; `topic read` for the device is the expected direction. The source ACL, HEAD content, live ACL, and the pre-change backups have matching SHA-256 hashes. No ACL correction was necessary, so no live ACL file was overwritten and no broker restart/reload was performed. No command was sent.

The separately observed SUBACK `0` was for a device subscription attempt on a write-only RFID scan topic; the device did not receive the test payload. It is recorded as partial evidence only and is not a command-topic test.

## Git checks

Git was found at `C:\Program Files\Git\cmd\git.exe`; the requested PowerShell read-only checks ran:

- `git status --short`: success. Existing tracked modifications and untracked files were present before this Phase 3 report was added. No checkout/reset/stash/commit/push was done.
- `git diff --stat`: success; **14 tracked files changed, 233 insertions, 78 deletions**. Untracked files are not included in that statistic.
- `git diff --check`: exit code 2 due to trailing whitespace at `docs/DEVELOPMENT_STATUS.md:3`. Git also emitted line-ending conversion warnings for modified files. No changes were made to correct them.

### Empty `--format` and `-f` files

| File | Status/evidence | Origin |
|---|---|---|
| Workspace `--format` | Zero bytes; created/modified 2026-12-20 13:48:51 +07:00; Git reports untracked. | Unknown. No content or tracked history exists to establish its creator. |
| Workspace `-f` | Zero bytes; created/modified 2026-12-20 13:48:43 +07:00; Git reports untracked. | Unknown. No content or tracked history exists to establish its creator. |

Both files were inspected and preserved. Their timestamps alone are insufficient to attribute their origin; no deletion is recommended without further provenance.

## Remaining limits / actions requiring separate approval

1. Provide an approved non-production Admin/Staff test identity through a secure local mechanism to complete live authenticated role checks. Do not paste credentials or tokens into chat.
2. No ACL change/restart is currently indicated; the live `/cmd` rule already matches the backend-to-device contract. Automatic reconnect after broker restart remains untested.
3. Approve a dedicated isolated database/test environment before running ingestion topics that persist telemetry or alerts.
4. Provide the OpenAPI document in an approved non-production profile if path-by-path documentation parity is required. Production docs remain disabled.

No application source, environment, active ACL, database, running service, or persistent business data was changed in Phase 3. The approved ACL backups are `infrastructure/mosquitto/config/acl.phase3-20261222.bak` and `/mosquitto/auth/acl.phase3-20261222.bak`; helper container `tms-wms-phase3-acl-backup` is exited and retained.
