// ESP32 Temperature Sensor (DS18B20) -> MQTT Publisher (TMS-WMS-IoT)
// Libraries: WiFi, PubSubClient, ArduinoJson, OneWire, DallasTemperature
#include <WiFi.h>
#include <PubSubClient.h>
#include <ArduinoJson.h>
#include <OneWire.h>
#include <DallasTemperature.h>
#include <time.h>

// ---- Configuration (replace locally before flashing; do NOT commit real credentials) ----
const char* WIFI_SSID = "CHANGE_ME_WIFI";
const char* WIFI_PASS = "CHANGE_ME_PASS";
const char* MQTT_HOST = "192.168.1.100";
const int MQTT_PORT = 1883;
const char* MQTT_USER = "tmswms_device";
const char* MQTT_PASS = "CHANGE_ME_MQTT";

const char* SITE_CODE = "HCM01";
const char* DEVICE_ID = "esp32-temp-01";
const char* ZONE_CODE = "COLD-A";
const int ONE_WIRE_BUS = 4; // GPIO4 for DS18B20 data pin (with 4.7k pull-up resistor)
const unsigned long PUBLISH_INTERVAL_MS = 10000UL;
const unsigned long RECONNECT_INTERVAL_MS = 5000UL;

OneWire oneWire(ONE_WIRE_BUS);
DallasTemperature sensors(&oneWire);
WiFiClient wifiClient;
PubSubClient mqtt(wifiClient);

unsigned long msgSeq = 0;
unsigned long lastPublishMs = 0;
unsigned long lastReconnectMs = 0;

String currentUtcIso() {
  struct tm timeinfo;
  if (!getLocalTime(&timeinfo, 200)) {
    return "";
  }
  char buf[32];
  strftime(buf, sizeof(buf), "%Y-%m-%dT%H:%M:%SZ", &timeinfo);
  return String(buf);
}

void publishStatus(const char* status) {
  StaticJsonDocument<256> doc;
  doc["deviceId"] = DEVICE_ID;
  doc["status"] = status;
  doc["firmwareVersion"] = "1.0.0";
  doc["ipAddress"] = WiFi.localIP().toString();
  String ts = currentUtcIso();
  if (ts.length() > 0) doc["timestamp"] = ts;

  char buf[256];
  serializeJson(doc, buf);
  String topic = String("tmswms/v1/") + SITE_CODE + "/devices/" + DEVICE_ID + "/status";
  mqtt.publish(topic.c_str(), buf, true);
}

void ensureWifi() {
  if (WiFi.status() == WL_CONNECTED) return;
  Serial.println("[WIFI] Reconnecting...");
  WiFi.disconnect();
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  unsigned long start = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - start < 10000UL) {
    delay(250);
  }
  if (WiFi.status() == WL_CONNECTED) {
    configTime(0, 0, "pool.ntp.org", "time.nist.gov");
    Serial.print("[WIFI] Connected IP=");
    Serial.println(WiFi.localIP());
  }
}

void ensureMqtt() {
  if (mqtt.connected() || WiFi.status() != WL_CONNECTED) return;
  unsigned long now = millis();
  if (now - lastReconnectMs < RECONNECT_INTERVAL_MS) return;
  lastReconnectMs = now;

  String lwtTopic = String("tmswms/v1/") + SITE_CODE + "/devices/" + DEVICE_ID + "/status";
  String lwtPayload = String("{\"deviceId\":\"") + DEVICE_ID + "\",\"status\":\"OFFLINE\"}";

  Serial.println("[MQTT] Connecting...");
  if (mqtt.connect(DEVICE_ID, MQTT_USER, MQTT_PASS, lwtTopic.c_str(), 1, true, lwtPayload.c_str())) {
    Serial.println("[MQTT] Connected");
    publishStatus("ONLINE");
  } else {
    Serial.print("[MQTT] Failed rc=");
    Serial.println(mqtt.state());
  }
}

void publishTemperature(float tempC) {
  StaticJsonDocument<320> doc;
  doc["messageId"] = String(DEVICE_ID) + "-" + String(++msgSeq) + "-" + String(millis());
  doc["deviceId"] = DEVICE_ID;
  doc["zoneCode"] = ZONE_CODE;
  doc["sensorType"] = "DS18B20";
  doc["temperatureC"] = serialized(String(tempC, 2));
  String ts = currentUtcIso();
  if (ts.length() > 0) doc["recordedAt"] = ts;

  char buf[320];
  serializeJson(doc, buf);
  String topic = String("tmswms/v1/") + SITE_CODE + "/temperature/" + DEVICE_ID + "/telemetry";
  bool ok = mqtt.publish(topic.c_str(), buf, false);
  Serial.printf("[TEMP] %.2f C -> %s (ok=%d)\n", tempC, topic.c_str(), ok);
}

void setup() {
  Serial.begin(115200);
  sensors.begin();
  WiFi.mode(WIFI_STA);
  ensureWifi();
  mqtt.setServer(MQTT_HOST, MQTT_PORT);
  mqtt.setKeepAlive(30);
}

void loop() {
  ensureWifi();
  ensureMqtt();
  mqtt.loop();

  unsigned long now = millis();
  if (mqtt.connected() && now - lastPublishMs >= PUBLISH_INTERVAL_MS) {
    lastPublishMs = now;
    sensors.requestTemperatures();
    float tempC = sensors.getTempCByIndex(0);
    if (tempC == DEVICE_DISCONNECTED_C || tempC < -55.0f || tempC > 125.0f) {
      Serial.printf("[TEMP] Sensor read error (value=%.2f), skipping publish\n", tempC);
      return;
    }
    publishTemperature(tempC);
  }
}
