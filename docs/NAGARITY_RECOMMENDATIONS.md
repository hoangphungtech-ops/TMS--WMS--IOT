# NAGARITY RECOMMENDATIONS — TMS-WMS-IoT

Updated: 2026-12-28 (Asia/Ho_Chi_Minh)

## Priority 1 (Before Final Demo / 10 Jan 2027)
1. **Sync MQTT env variables into local `.env`:** Store `MQTT_USERNAME` and `MQTT_PASSWORD` in gitignored `.env` (matching `tms-wms-mosquitto-auth/passwd`) so plain `docker compose --profile full up -d` works cleanly without passing env vars manually from memory.
2. **Browser E2E check on `/temperature`:** Open `http://localhost:3000/temperature`, confirm `WS: CONNECTED` badge, run `python iot\simulator\iot_simulator.py --mode http ...` (or `mosquitto_pub`) and visually confirm live temperature cards and alerts update without refresh.
3. **Flash & verify real ESP32 hardware:** Configure local Wi-Fi + `tmswms_device` credentials in `iot/esp32-temp/esp32_temp.ino` (never commit real passwords), wire DS18B20 on GPIO4 with 4.7k pull-up resistor, and verify real readings + LWT offline alert when unplugged.

## Priority 2 (Security & Quality Hardening)
4. **Plan `react-router-dom` v7 upgrade:** Address GHSA-x8j4-g9rr-8j87 (ReDoS) reported in `frontend/audit-report.json` with a dedicated regression test pass.
5. **Disable SpringDoc in `test`/noise cleanup & add JaCoCo coverage:** Configure JaCoCo in `backend/pom.xml` to track line/branch coverage across WMS, TMS, and IoT services.
6. **Upgrade `TrackingPage` & `AlertsPage` to use `stomp.ts`:** Reuse the new zero-dependency auto-reconnecting STOMP client (`frontend/src/lib/stomp.ts`) instead of polling every 8s on Tracking.
7. **Complete remaining Frontend CRUD forms:** Add UI forms for creating Zones/Bins (`WarehousesPage`), Trips/Assignments/POD (`TransportPage`), Vehicles/Drivers (`FleetPage`), and registering devices (`IotPage`).

## Priority 3 (Production / LAN Operations)
8. **Enable MQTT TLS (`8883`):** Move from local LAN port `1883` to TLS before exposing broker beyond `127.0.0.1` / trusted LAN.
9. **Remove stray root files & stale backups:** After verifying, manually clean untracked 0-byte files (`--format`, `-f`) and exited container `tms-wms-phase3-acl-backup` once no longer needed.
10. **Clean Git checkpoint:** Review `git diff`, run `git diff --check`, and create a clean commit on `backup-truoc-khi-sua` (never committing `.env`, `passwd`, or secrets).
