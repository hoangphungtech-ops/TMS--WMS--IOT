// ESP32 RFID Reader (RC522 / MFRC522) -> MQTT Publisher (TMS-WMS-IoT)
// Libraries: WiFi, PubSubClient, ArduinoJson, MFRC522
#include <WiFi.h>
#include <PubSubClient.h>
#include <ArduinoJson.h>

const char* WIFI_SSID = "CHANGE_ME_WIFI";
const char* WIFI_PASS = "CHANGE_ME_PASS";
const char* MQTT_HOST = "192.168.1.100";
const int MQTT_PORT = 1883;
const char* MQTT_USER = "tmswms_device";
const char* MQTT_PASS = "CHANGE_ME_MQTT";
const char* SITE_CODE = "HCM01";
const char* DEVICE_ID = "esp32-rfid-01";

WiFiClient wifiClient;
PubSubClient mqtt(wifiClient);
unsigned long msgSeq = 0;

void publishStatus(const char* status) {
  StaticJsonDocument<192> doc;
  doc["deviceId"] = DEVICE_ID;
  doc["status"] = status;
  doc["firmwareVersion"] = "1.0.0";
  char buf[192];
  serializeJson(doc, buf);
  String topic = String("tmswms/v1/") + SITE_CODE + "/devices/" + DEVICE_ID + "/status";
  mqtt.publish(topic.c_str(), buf, true);
}

void publishRfidScan(const char* rfidTag, const char* zoneCode, const char* binCode, int rssi) {
  StaticJsonDocument<256> doc;
  doc["messageId"] = String(DEVICE_ID) + "-" + String(++msgSeq);
  doc["deviceId"] = DEVICE_ID;
  doc["rfidTag"] = rfidTag;
  doc["zoneCode"] = zoneCode;
  doc["binCode"] = binCode;
  doc["direction"] = "IN";
  doc["rssi"] = rssi;
  char buf[256];
  serializeJson(doc, buf);
  String topic = String("tmswms/v1/") + SITE_CODE + "/rfid/" + DEVICE_ID + "/scan";
  mqtt.publish(topic.c_str(), buf, false);
}

void connectMqtt() {
  String lwtTopic = String("tmswms/v1/") + SITE_CODE + "/devices/" + DEVICE_ID + "/status";
  String lwtPayload = String("{\"deviceId\":\"") + DEVICE_ID + "\",\"status\":\"OFFLINE\"}";
  while (!mqtt.connected()) {
    if (mqtt.connect(DEVICE_ID, MQTT_USER, MQTT_PASS, lwtTopic.c_str(), 1, true, lwtPayload.c_str())) {
      publishStatus("ONLINE");
    } else {
      delay(3000);
    }
  }
}

void setup() {
  Serial.begin(115200);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  while (WiFi.status() != WL_CONNECTED) delay(500);
  mqtt.setServer(MQTT_HOST, MQTT_PORT);
}

void loop() {
  if (!mqtt.connected()) connectMqtt();
  mqtt.loop();
  // Wire MFRC522 UID read here and call publishRfidScan(uid, "RCV", "RCV-01-01", -45);
  delay(100);
}
