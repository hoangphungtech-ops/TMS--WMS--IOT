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

## Khởi chạy nhanh (Windows PowerShell)

Yêu cầu: JDK 25, Maven, Node.js/npm, Docker Compose. Sao chép `.env.example` thành `.env` và đặt giá trị riêng trước khi chạy. Không commit bí mật.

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
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - Tài khoản dev mặc định (từ `DevBootstrapRunner`, có thể đổi qua env): `admin` / `wh_manager` / `wh_staff` / `dispatcher` / `driver1` / `iot_viewer`.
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

## Đóng góp và kiểm thử

Tích hợp nền tảng Spring Boot Modular Monolith, MySQL/Flyway và các module WMS, TMS, IoT; mô phỏng dữ liệu RFID/GPS. [Commit nền tảng](https://github.com/hoangphungtech-ops/TMS--WMS--IOT/commit/ff4b7aa60fbd654d66065c78b7c7d497838b4d82).

- [Báo cáo kiểm thử ngày 19/12/2026](docs/DEVELOPMENT_STATUS.md): 8/8 backend tests, frontend build và một lượt smoke với MySQL/HTTP simulator đạt theo báo cáo.
- GitHub Actions workflow kiểm tra backend Maven và frontend build trên mỗi pull request/push vào main. Kết quả CI xem tại tab Actions, không mặc định coi là đạt.
- Broker MQTT live và quá trình build full-stack Docker vẫn cần thực nghiệm lại; các bước xác minh được ghi trong báo cáo phát triển.
