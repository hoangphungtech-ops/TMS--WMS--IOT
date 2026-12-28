# TMS-WMS-IoT Platform

Hệ thống quản lý vận tải (TMS), quản lý kho (WMS) và IoT theo kiến trúc **Modular Monolith**.

## Kiến trúc & Công nghệ
- **Backend (`backend/`):** Java 25 LTS, Spring Boot 4.0.11, Spring Security (JWT + RBAC), Spring Data JPA, Flyway, WebSocket/STOMP, Eclipse Paho MQTT, OpenAPI/Swagger, ArchUnit.
- **Database:** MySQL 8.4 (`utf8mb4`, volume `tms-wms-mysql-data` được bảo toàn). Migration nguồn chân lý duy nhất: `backend/src/main/resources/db/migration`.
- **Frontend (`frontend/`):** React 18, TypeScript, Vite, React Router, Leaflet (GPS Tracking).
- **IoT (`iot/`):** Eclipse Mosquitto v2 (auth + ACL), ESP32 RFID & GPS sketches, Python simulator (`iot/simulator/iot_simulator.py`).

## Tài liệu
- [Kiến trúc Modular Monolith](docs/architecture/ARCHITECTURE.md)
- [ADR](docs/architecture/ADR.md)
- [ERD & Data Dictionary](docs/architecture/ERD_DATA_DICTIONARY.md)
- [API & MQTT Contract](docs/api/API_MQTT_CONTRACT.md)
- [Trạng thái phát triển](docs/DEVELOPMENT_STATUS.md)
- [Technical audit](docs/TECHNICAL_AUDIT.md)
- [Implementation report](docs/IMPLEMENTATION_REPORT.md)
- [Test report](docs/TEST_REPORT.md)
- [API test results](docs/API_TEST_RESULTS.md)
- [Deployment guide](docs/DEPLOYMENT_GUIDE.md)

## Khởi chạy nhanh (Windows PowerShell)

1. **Kiểm tra / validate Docker Compose (giữ nguyên volume MySQL):**
   ```powershell
   docker compose -f infrastructure\docker-compose.yml --env-file .env config --quiet
   docker compose -f infrastructure\docker-compose.yml --env-file .env up -d mysql
   ```
2. **Chạy test Backend:**
   ```powershell
   .\scripts\run-tests.ps1
   ```
3. **Chạy Backend (tự nạp `.env`, Flyway migrate lên MySQL 8.4):**
   ```powershell
   .\scripts\start-backend.ps1
   ```
   - Health: `http://localhost:8080/actuator/health`
   - Swagger UI (development profile only): `http://localhost:8080/swagger-ui.html` (disabled by default in production).
   - `DevBootstrapRunner` chỉ tạo tài khoản nếu bật `APP_SEED_DEMO_USERS` và cung cấp rõ `APP_DEFAULT_ADMIN_PASSWORD` cùng `APP_DEFAULT_DEMO_PASSWORD`; không có mật khẩu mặc định trong source.
4. **Chạy Frontend:**
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
   Mở `http://localhost:5173`.
5. **Chạy IoT Simulator (không cần phần cứng):**
   ```powershell
   python iot\simulator\iot_simulator.py --mode http --base-url http://localhost:8080 --username admin --password <DEV_PASSWORD>
   ```
6. **Chạy full stack Docker (sau khi cấu hình `JWT_SECRET` trong `.env` và `passwd` cho Mosquitto):**
   ```powershell
   docker compose -f infrastructure\docker-compose.yml --env-file .env --profile full up -d --build
   ```

> **Lưu ý an toàn:** KHÔNG chạy `docker compose down -v` để bảo toàn dữ liệu trong volume `tms-wms-mysql-data`.
