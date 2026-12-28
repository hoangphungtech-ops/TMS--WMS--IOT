# MQTT and Flyway Report — TMS-WMS-IoT

**Audit time:** 2026-12-22 04:26 UTC+07:00  
**Scope:** Read-only broker/backend configuration metadata and logs. No MQTT messages were published and no database query or migration was run.

| Hạng mục | Trạng thái | Bằng chứng thực tế | Nhận xét |
|---|---|---|---|
| Mosquitto process | PASS | Container `tms-wms-mosquitto` is Up and Healthy with restart count 0. | Broker health check is passing. |
| Broker configuration | PASS | `mosquitto.conf` sets `allow_anonymous false`, a password file at `/mosquitto/auth/passwd`, an ACL file at `/mosquitto/auth/acl`, and listener `1883`. | Configuration requires broker authentication and ACL checks; actual auth was not attempted in this audit. |
| Password/ACL file availability | PASS | Container-side read checks reported `/mosquitto/auth/passwd` and `/mosquitto/auth/acl` readable. | File contents and credential values were not read or disclosed. |
| Recent broker log | PASS (bounded) | Last 150 broker-log lines were examined by category; 0 Error/Warning lines and 0 ACL/auth denial lines matched. | This is a bounded log-window check, not proof that no historical broker issue occurred. No message traffic was generated. |
| MQTT ingestion/authentication | NOT TESTED | No MQTT connection or publish was made during the current read-only audit. | Broker availability alone does not prove RFID/GPS ingestion or device authentication. |
| Flyway database connection | PASS | Backend log identifies a Flyway connection to MySQL 8.4 at the configured internal database endpoint; the application subsequently logged `Started TmsWmsApplication`. | Backend startup establishes a successful database connection at startup. |
| Flyway migration outcome/count | NOT TESTED | No explicit migration/applied-version summary was present in the inspected backend log output. | Do not infer migration count or schema state from application startup alone. |
| Flyway/MySQL compatibility warning | FAIL (warning present) | Flyway log warns MySQL 8.4 is newer than the latest version it has been verified with (8.1). | Runtime connection/startup succeeded, but version verification warning remains. |
| Backend errors | PASS (bounded) | Last 250 backend log lines: 0 uppercase `ERROR` lines, 1 uppercase `WARN` line, 0 `Exception` lines. | The warning is the MySQL/Flyway compatibility notice above. |

## Conclusion

The Mosquitto service is healthy, its configured auth/ACL files are readable, and the sampled broker log window contains no error/warning or ACL-denial matches. MQTT authentication and ingestion were intentionally not exercised because this audit was restricted to GET/status/log reads. Flyway connected to MySQL 8.4 and the backend started, but the log includes a compatibility warning and does not provide direct migration-count evidence.
