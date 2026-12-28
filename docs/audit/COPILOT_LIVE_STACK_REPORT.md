# Live Stack Report — TMS-WMS-IoT

**Audit time:** 2026-12-22 04:26 UTC+07:00  
**Scope:** Read-only container/status/log checks and HTTP GET probes. No source, environment, credential, container, image, volume, or database changes were made.

| Hạng mục | Trạng thái | Bằng chứng thực tế | Nhận xét |
|---|---|---|---|
| Docker daemon | PASS | `docker info` succeeded. | Docker daemon responded. |
| Docker Compose (`full`) | PASS | `docker compose --profile full --env-file .env -f infrastructure\docker-compose.yml ps -a` listed four services; all were Up and Healthy. | No Exited/Restarting service appeared. |
| Backend container | PASS | `tms-wms-backend`, image `infrastructure-backend`, `Up 32 hours (healthy)`, `127.0.0.1:8080->8080/tcp`, restart count 0. | Container health is good. |
| Frontend container | PASS | `tms-wms-frontend`, image `infrastructure-frontend`, `Up 31 hours (healthy)`, `127.0.0.1:3000->80/tcp`, restart count 0. | Container health is good. |
| Mosquitto container | PASS | `tms-wms-mosquitto`, image `eclipse-mosquitto:2`, `Up 32 hours (healthy)`, `127.0.0.1:1883->1883/tcp`, restart count 0. | Broker is running; no publish was sent during this read-only audit. |
| MySQL container | PASS | `tms-wms-mysql`, image `mysql:8.4`, `Up 39 hours (healthy)`, `127.0.0.1:3306->3306/tcp`, restart count 0. | Database container is healthy. |
| Backend health | PASS | `GET /actuator/health`, `/actuator/health/readiness`, and `/actuator/health/liveness` returned HTTP 200; JSON status `UP`. | Backend reports readiness and liveness. |
| Frontend HTTP | PASS | `GET http://127.0.0.1:3000/` and `/healthz` returned HTTP 200. | Nginx serves the application and its health endpoint. |
| Persistent MySQL volume | NOT TESTED | Volume attachment was not queried in this audit. | No volume operation was attempted. Prior audit reported the volume remained mounted; that is not a fresh check here. |

## Assessment

The four services selected by the `full` Compose profile are running and healthy, and their host ports are bound to loopback addresses. This is evidence of local-stack availability, not a complete functional or production-readiness certification.
