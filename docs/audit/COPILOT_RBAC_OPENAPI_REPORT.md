# RBAC and OpenAPI Report — TMS-WMS-IoT

**Audit time:** 2026-12-22 04:26 UTC+07:00  
**Scope:** Anonymous GET requests only; no credentials or tokens were used.

| Hạng mục | Trạng thái | Bằng chứng thực tế | Nhận xét |
|---|---|---|---|
| Anonymous REST authentication | PASS (sampled) | `GET http://127.0.0.1:8080/api/v1/users` returned HTTP 401. | This endpoint rejects the unauthenticated request. |
| Frontend `/api` proxy authentication | PASS (sampled) | `GET http://127.0.0.1:3000/api/v1/reports/dashboard` returned HTTP 401. Nginx configuration proxies `/api/` to `backend:8080`. | Consistent with an auth-protected API through the frontend route. |
| Full RBAC role/endpoint matrix | NOT TESTED | No token/account was supplied or used. Only the two anonymous requests above were performed. | These probes do not establish authorization rules for authenticated roles or every endpoint. |
| OpenAPI JSON | PASS (disabled in production) | `GET /v3/api-docs` returned HTTP 404. Compose sets `SPRING_PROFILES_ACTIVE: prod`. | OpenAPI is not available in the current production-profile runtime. |
| Swagger short route | PASS (disabled in production) | `GET /swagger-ui.html` returned HTTP 404. | Expected for the production profile checked. |
| Swagger index route | PASS (disabled in production) | `GET /swagger-ui/index.html` returned HTTP 404. | Expected for the production profile checked. |

## Conclusion

The tested anonymous calls were denied with 401, and documentation routes were unavailable with 404 under the production profile. **RBAC is only partially verified**: no authenticated user roles, permission boundaries, or full endpoint matrix were exercised. OpenAPI/Swagger is not available in this live environment.
