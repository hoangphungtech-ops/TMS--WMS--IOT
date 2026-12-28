# API Test Results — TMS-WMS-IoT

**Date:** 2026-12-20  
All response bodies and tokens were kept out of the report.

## Authentication and authorization

| Request | Identity | Result |
|---|---|---|
| `POST /api/v1/auth/login` | ADMIN documented development candidate | 200; JWT issued. |
| `GET /api/v1/auth/me` | ADMIN | 200. |
| `GET /api/v1/users` | Anonymous | 401. |
| `GET /api/v1/users` | ADMIN | 200. |
| `GET /api/v1/users` | IOT_VIEWER | 403. |
| `GET /api/v1/warehouses` | Anonymous | 401. |
| `GET /api/v1/reports/dashboard` | Anonymous | 401. |

The successful login with documented development credentials is a **critical security failure** for production. Rotate the persisted accounts; no credential values are recorded here.

## Read-only module APIs

All requests below returned 200 when called with an ADMIN JWT. No CRUD writes were made.

| Module | Request |
|---|---|
| Dashboard | `GET /api/v1/reports/dashboard` |
| Warehouses | `GET /api/v1/warehouses` |
| Inventory | `GET /api/v1/products`, `GET /api/v1/inventory/balances` |
| Transport | `GET /api/v1/shipments?size=5`, `GET /api/v1/trips?size=5` |
| Fleet | `GET /api/v1/vehicles`, `GET /api/v1/drivers` |
| Tracking | `GET /api/v1/tracking/vehicles/latest` |
| IoT | `GET /api/v1/iot/devices`, `GET /api/v1/iot/rfid-scans?size=1` |
| Alerts | `GET /api/v1/alerts?size=1` |

## CORS and production documentation

| Probe | Result |
|---|---|
| OPTIONS preflight from configured `http://localhost:3000` | 200; matching allow-origin header. |
| OPTIONS preflight from an unconfigured origin | 403. |
| `GET /actuator/health` | 200. |
| `GET /v3/api-docs` in production profile | 404. |
| `GET /swagger-ui/index.html` in production profile | 404. |

## MQTT and STOMP API-adjacent checks

- Broker accepted valid device credentials and rejected invalid credentials.
- Device ACL rejected publish to the backend-only health topic.
- RFID/GPS messages reached the ingestion adapter; duplicate IDs were recognized.
- Authenticated STOMP subscription to `/topic/iot/rfid` received a live MQTT-triggered message.
- Alert API was read successfully. Registered-device LWT-to-alert persistence and live alerts-topic delivery were not exercised.

## Scope limitations

No browser session or frontend CRUD workflow was used. This report does not certify every endpoint/role combination or every validation/error response.
