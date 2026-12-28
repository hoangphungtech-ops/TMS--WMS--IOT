package com.tmswms;

import com.tmswms.common.exception.ApiException;
import com.tmswms.config.MqttProperties;
import com.tmswms.iot.api.IotDtos.*;
import com.tmswms.iot.application.IotService;
import com.tmswms.iot.domain.IotEnums.AlertType;
import com.tmswms.iot.domain.IotEnums.DeviceStatus;
import com.tmswms.iot.domain.IotEnums.DeviceType;
import com.tmswms.iot.infrastructure.MqttIngestionAdapter;
import com.tmswms.warehouse.api.WarehouseDtos.CreateWarehouseRequest;
import com.tmswms.warehouse.application.WarehouseService;
import jakarta.validation.Validator;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TemperatureWorkflowTest {

    @Autowired WarehouseService warehouseService;
    @Autowired IotService iotService;
    @Autowired ObjectMapper objectMapper;
    @Autowired Validator validator;
    @Autowired MqttProperties mqttProperties;

    @Test
    void temperatureNormalOutOfRangeDuplicateCooldownValidationAndConcurrency() {
        var wh = warehouseService.createWarehouse(new CreateWarehouseRequest(
                "WH-TEMP-1", "Cold Chain DC", "10 Cold St",
                new BigDecimal("10.81"), new BigDecimal("106.63"), "Asia/Ho_Chi_Minh"));

        iotService.registerDevice(new RegisterDeviceRequest(
                "esp32-temp-t1", DeviceType.ESP32_TEMPERATURE, "Cold Sensor 1", "HCM01", wh.id(), null, "1.0.0"));
        iotService.registerDevice(new RegisterDeviceRequest(
                "esp32-temp-t2", DeviceType.ESP32_TEMPERATURE, "Cold Sensor 2", "HCM01", wh.id(), null, "1.0.0"));

        long alertsBefore = iotService.listAlerts(null, PageRequest.of(0, 100)).content().stream()
                .filter(a -> a.alertType() == AlertType.TEMPERATURE_OUT_OF_RANGE && "esp32-temp-t1".equals(a.deviceId()))
                .count();

        // 1. Normal reading (5.0C inside [2.0, 8.0]) -> PROCESSED, no alert
        var ok = iotService.ingestTemperature(new TemperatureIngestRequest(
                "temp-m-1", "esp32-temp-t1", new BigDecimal("5.00"), new BigDecimal("60.0"),
                "COLD-A", "DS18B20", Instant.now()));
        assertEquals("PROCESSED", ok.status());
        assertEquals(DeviceStatus.ONLINE, iotService.listDevices().stream()
                .filter(d -> d.deviceId().equals("esp32-temp-t1")).findFirst().orElseThrow().status());

        // 2. Duplicate messageId -> DUPLICATE
        var dup = iotService.ingestTemperature(new TemperatureIngestRequest(
                "temp-m-1", "esp32-temp-t1", new BigDecimal("5.00"), new BigDecimal("60.0"),
                "COLD-A", "DS18B20", Instant.now()));
        assertEquals("DUPLICATE", dup.status());

        // 3. Out-of-range (10.0C > 8.0C) -> OUT_OF_RANGE + 1 alert
        var hot1 = iotService.ingestTemperature(new TemperatureIngestRequest(
                "temp-m-2", "esp32-temp-t1", new BigDecimal("10.00"), null,
                "COLD-A", "DS18B20", Instant.now().plusSeconds(5)));
        assertEquals("OUT_OF_RANGE", hot1.status());

        // 4. Repeated out-of-range (10.5C) within cooldown -> saved, NO duplicate alert
        var hot2 = iotService.ingestTemperature(new TemperatureIngestRequest(
                "temp-m-3", "esp32-temp-t1", new BigDecimal("10.50"), null,
                "COLD-A", "DS18B20", Instant.now().plusSeconds(10)));
        assertEquals("OUT_OF_RANGE", hot2.status());

        long alertsAfter = iotService.listAlerts(null, PageRequest.of(0, 100)).content().stream()
                .filter(a -> a.alertType() == AlertType.TEMPERATURE_OUT_OF_RANGE && "esp32-temp-t1".equals(a.deviceId()))
                .count();
        assertEquals(alertsBefore + 1, alertsAfter, "Alert cooldown must prevent duplicate alerts");

        // 5. Invalid sensor error (-127.0C DS18B20 disconnected) and missing deviceId rejected
        assertThrows(ApiException.class, () -> iotService.ingestTemperature(new TemperatureIngestRequest(
                "temp-err-1", "esp32-temp-t1", new BigDecimal("-127.00"), null, "COLD-A", "DS18B20", Instant.now())));
        assertThrows(ApiException.class, () -> iotService.ingestTemperature(new TemperatureIngestRequest(
                "temp-err-2", "", new BigDecimal("5.00"), null, "COLD-A", "DS18B20", Instant.now())));

        // 6. Concurrent multi-device writes preserve all unique records
        ExecutorService pool = Executors.newFixedThreadPool(4);
        AtomicInteger savedCount = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            int idx = i;
            String dev = (i % 2 == 0) ? "esp32-temp-t1" : "esp32-temp-t2";
            futures.add(pool.submit(() -> {
                var res = iotService.ingestTemperature(new TemperatureIngestRequest(
                        "temp-conc-" + idx, dev, new BigDecimal("4.50"), null,
                        "COLD-B", "DS18B20", Instant.now().plusSeconds(idx)));
                if ("PROCESSED".equals(res.status())) savedCount.incrementAndGet();
            }));
        }
        for (Future<?> f : futures) {
            assertDoesNotThrow(() -> f.get(15, TimeUnit.SECONDS));
        }
        pool.shutdown();
        assertEquals(8, savedCount.get());

        // 7. MQTT adapter handles valid, missing deviceId, and malformed JSON without crashing
        MqttIngestionAdapter adapter = new MqttIngestionAdapter(mqttProperties, iotService, objectMapper, validator);
        String topic = "tmswms/v1/HCM01/temperature/esp32-temp-t2/telemetry";
        assertDoesNotThrow(() -> adapter.messageArrived(topic, msg("{\"not-json")));
        assertDoesNotThrow(() -> adapter.messageArrived(topic, msg("{\"messageId\":\"bad-1\",\"temperatureC\":5.0}")));
        assertDoesNotThrow(() -> adapter.messageArrived(topic, msg(
                "{\"messageId\":\"mqtt-temp-1\",\"deviceId\":\"esp32-temp-t2\",\"temperatureC\":4.25,\"zoneCode\":\"COLD-B\",\"sensorType\":\"DS18B20\"}")));
        assertEquals(1, iotService.listTemperatureReadings("esp32-temp-t2", null, null, PageRequest.of(0, 50))
                .content().stream().filter(r -> "mqtt-temp-1".equals(r.messageId())).count());

        // 8. Query thresholds matches configured values
        var th = iotService.getTemperatureThresholds();
        assertEquals(2.0, th.minC());
        assertEquals(8.0, th.maxC());
        assertEquals(300L, th.alertCooldownSeconds());
    }

    private static MqttMessage msg(String body) {
        return new MqttMessage(body.getBytes(StandardCharsets.UTF_8));
    }
}
