"""
TMS-WMS-IoT Simulator (No physical ESP32 hardware required).
Supports HTTP mode (default, zero extra Python deps) and MQTT mode (requires paho-mqtt).
Includes RFID, GPS, and DS18B20 Temperature telemetry + duplicate + alert dedup checks.

Usage:
  python iot_simulator.py --mode http --base-url http://localhost:8080 --username admin --password <PASS>
  python iot_simulator.py --mode mqtt --broker localhost --port 1883 --mqtt-user tmswms_device --mqtt-pass <PASS>
"""
import argparse
import datetime
import json
import random
import time
import urllib.error
import urllib.request
import uuid


def utc_now_iso() -> str:
    return datetime.datetime.now(datetime.timezone.utc).isoformat().replace("+00:00", "Z")


def http_json(url: str, method: str = "GET", body: dict | None = None, token: str | None = None) -> dict:
    data = json.dumps(body).encode("utf-8") if body is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=10) as resp:
        raw = resp.read().decode("utf-8")
        return json.loads(raw) if raw else {}


def build_route_points():
    return [
        (10.810583, 106.630512, 32.0),
        (10.802100, 106.645800, 48.5),
        (10.793400, 106.662300, 56.0),
        (10.785900, 106.681200, 88.5),  # triggers OVERSPEED alert (>80 km/h)
        (10.776889, 106.700806, 25.0),
    ]


def build_temperature_readings():
    return [
        ("COLD-A", 4.80),   # normal (within [2.0, 8.0])
        ("COLD-A", 5.40),   # normal
        ("COLD-A", 10.00),  # out of range -> creates alert
        ("COLD-A", 10.25),  # repeated out of range -> deduped within cooldown
    ]


def run_http(args):
    login = http_json(
        f"{args.base_url}/api/v1/auth/login",
        method="POST",
        body={"username": args.username, "password": args.password},
    )
    token = login["accessToken"]
    print("[SIM] Authenticated via JWT")

    # Known + duplicate + unknown RFID scans
    for idx, tag in enumerate(["TAG-SKU-1001", "TAG-SKU-1002", "TAG-UNKNOWN-SIM"], start=1):
        payload = {
            "messageId": f"sim-rfid-{uuid.uuid4().hex[:10]}",
            "deviceId": "esp32-rfid-01",
            "rfidTag": tag,
            "zoneCode": "RCV",
            "binCode": "RCV-01-01",
            "direction": "IN" if idx <= 2 else "CHECK",
            "rssi": random.randint(-60, -38),
            "eventTime": utc_now_iso(),
        }
        res = http_json(f"{args.base_url}/api/v1/iot/rfid-scans/ingest", "POST", payload, token)
        print(f"[SIM][RFID] tag={tag} -> {res}")
        if idx == 1:
            dup = http_json(f"{args.base_url}/api/v1/iot/rfid-scans/ingest", "POST", payload, token)
            print(f"[SIM][RFID-DUP] tag={tag} -> {dup}")

    # GPS route simulation
    for lat, lng, speed in build_route_points():
        payload = {
            "messageId": f"sim-gps-{uuid.uuid4().hex[:10]}",
            "deviceId": "esp32-gps-01",
            "vehiclePlate": "51C-123.45",
            "latitude": lat,
            "longitude": lng,
            "speedKmh": speed,
            "heading": 125.0,
            "altitudeM": 11.5,
            "accuracyM": 3.2,
            "batteryPct": random.randint(75, 95),
            "recordedAt": utc_now_iso(),
        }
        res = http_json(f"{args.base_url}/api/v1/iot/gps/ingest", "POST", payload, token)
        print(f"[SIM][GPS] ({lat}, {lng}) {speed}km/h -> {res}")
        time.sleep(args.interval)

    # Temperature simulation (normal + duplicate + out-of-range 10C + dedup)
    for idx, (zone, temp_c) in enumerate(build_temperature_readings(), start=1):
        payload = {
            "messageId": f"sim-temp-{uuid.uuid4().hex[:10]}",
            "deviceId": "esp32-temp-01",
            "zoneCode": zone,
            "sensorType": "DS18B20",
            "temperatureC": temp_c,
            "humidityPct": 62.5,
            "recordedAt": utc_now_iso(),
        }
        res = http_json(f"{args.base_url}/api/v1/iot/temperature/ingest", "POST", payload, token)
        print(f"[SIM][TEMP] {temp_c}C -> {res}")
        if idx == 1:
            dup = http_json(f"{args.base_url}/api/v1/iot/temperature/ingest", "POST", payload, token)
            print(f"[SIM][TEMP-DUP] {temp_c}C -> {dup}")
        time.sleep(args.interval)

    # Invalid temperature check (expects HTTP 400)
    try:
        http_json(
            f"{args.base_url}/api/v1/iot/temperature/ingest",
            "POST",
            {"messageId": f"sim-temp-bad-{uuid.uuid4().hex[:6]}", "deviceId": "esp32-temp-01", "temperatureC": -127.0},
            token,
        )
        print("[SIM][TEMP-INVALID] UNEXPECTED 200")
    except urllib.error.HTTPError as err:
        print(f"[SIM][TEMP-INVALID] rejected HTTP {err.code} (expected 400)")


def run_mqtt(args):
    import paho.mqtt.client as mqtt  # type: ignore

    client = mqtt.Client(client_id=f"tmswms-sim-{uuid.uuid4().hex[:6]}")
    if args.mqtt_user:
        client.username_pw_set(args.mqtt_user, args.mqtt_pass)
    client.will_set(
        f"tmswms/v1/{args.site_code}/devices/esp32-temp-01/status",
        json.dumps({"deviceId": "esp32-temp-01", "status": "OFFLINE", "timestamp": utc_now_iso()}),
        qos=1,
        retain=True,
    )
    client.connect(args.broker, args.port, keepalive=30)
    client.loop_start()

    for dev_id in ["esp32-gps-01", "esp32-temp-01"]:
        client.publish(
            f"tmswms/v1/{args.site_code}/devices/{dev_id}/status",
            json.dumps({"deviceId": dev_id, "status": "ONLINE", "firmwareVersion": "1.0.0-sim", "timestamp": utc_now_iso()}),
            qos=1,
            retain=True,
        )

    for tag in ["TAG-SKU-1001", "TAG-SKU-1002"]:
        payload = {
            "messageId": f"sim-rfid-{uuid.uuid4().hex[:10]}",
            "deviceId": "esp32-rfid-01",
            "rfidTag": tag,
            "zoneCode": "RCV",
            "binCode": "RCV-01-01",
            "direction": "IN",
            "rssi": -44,
            "eventTime": utc_now_iso(),
        }
        client.publish(f"tmswms/v1/{args.site_code}/rfid/esp32-rfid-01/scan", json.dumps(payload), qos=1)
        print(f"[SIM][MQTT-RFID] {tag}")

    for lat, lng, speed in build_route_points():
        payload = {
            "messageId": f"sim-gps-{uuid.uuid4().hex[:10]}",
            "deviceId": "esp32-gps-01",
            "vehiclePlate": "51C-123.45",
            "latitude": lat,
            "longitude": lng,
            "speedKmh": speed,
            "heading": 125.0,
            "batteryPct": 88,
            "recordedAt": utc_now_iso(),
        }
        client.publish(f"tmswms/v1/{args.site_code}/gps/esp32-gps-01/telemetry", json.dumps(payload), qos=1)
        print(f"[SIM][MQTT-GPS] ({lat}, {lng}) {speed}km/h")
        time.sleep(args.interval)

    for zone, temp_c in build_temperature_readings():
        payload = {
            "messageId": f"sim-temp-{uuid.uuid4().hex[:10]}",
            "deviceId": "esp32-temp-01",
            "zoneCode": zone,
            "sensorType": "DS18B20",
            "temperatureC": temp_c,
            "humidityPct": 60.0,
            "recordedAt": utc_now_iso(),
        }
        client.publish(f"tmswms/v1/{args.site_code}/temperature/esp32-temp-01/telemetry", json.dumps(payload), qos=1)
        print(f"[SIM][MQTT-TEMP] {temp_c}C")
        time.sleep(args.interval)

    client.loop_stop()
    client.disconnect()


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--mode", choices=["http", "mqtt"], default="http")
    p.add_argument("--base-url", default="http://localhost:8080")
    p.add_argument("--username", default="admin")
    p.add_argument("--password", default="Admin@123456")
    p.add_argument("--broker", default="localhost")
    p.add_argument("--port", type=int, default=1883)
    p.add_argument("--mqtt-user", default="tmswms_device")
    p.add_argument("--mqtt-pass", default="")
    p.add_argument("--site-code", default="HCM01")
    p.add_argument("--interval", type=float, default=0.5)
    args = p.parse_args()
    if args.mode == "http":
        run_http(args)
    else:
        run_mqtt(args)
