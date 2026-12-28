package com.tmswms.iot.infrastructure;

import tools.jackson.databind.ObjectMapper;
import com.tmswms.config.MqttProperties;
import com.tmswms.iot.api.IotDtos.DeviceHeartbeatRequest;
import com.tmswms.iot.api.IotDtos.GpsIngestRequest;
import com.tmswms.iot.api.IotDtos.RfidIngestRequest;
import com.tmswms.iot.application.IotService;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class MqttIngestionAdapter implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttIngestionAdapter.class);

    private final MqttProperties properties;
    private final IotService iotService;
    private final ObjectMapper objectMapper;
    private MqttClient client;
    private final java.util.concurrent.ScheduledExecutorService retryExecutor =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().factory());

    public MqttIngestionAdapter(MqttProperties properties, IotService iotService, ObjectMapper objectMapper) {
        this.properties = properties;
        this.iotService = iotService;
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void connect() {
        if (!properties.enabled()) {
            log.info("MQTT adapter disabled (app.mqtt.enabled=false)");
            return;
        }
        try {
            client = new MqttClient(properties.brokerUrl(), properties.clientId(), new MemoryPersistence());
            client.setCallback(this);
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);
            options.setConnectionTimeout(10);
            options.setKeepAliveInterval(30);
            if (properties.username() != null && !properties.username().isBlank()) {
                options.setUserName(properties.username());
                options.setPassword(properties.password() != null ? properties.password().toCharArray() : new char[0]);
            }
            tryConnect(options);
        } catch (Exception ex) {
            log.error("Invalid MQTT configuration: {}", ex.getMessage());
        }
    }

    private void tryConnect(MqttConnectOptions options) {
        try {
            client.connect(options);
            log.info("Connected to MQTT broker at {}", properties.brokerUrl());
        } catch (Exception ex) {
            log.warn("MQTT connection failed, retrying in 10s: {}", ex.getMessage());
            retryExecutor.schedule(() -> tryConnect(options), 10, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {
        try {
            String site = properties.siteCode();
            String[] topics = new String[]{
                    "tmswms/v1/" + site + "/rfid/+/scan",
                    "tmswms/v1/" + site + "/gps/+/telemetry",
                    "tmswms/v1/" + site + "/devices/+/status"
            };
            int[] qos = new int[]{properties.qos(), properties.qos(), properties.qos()};
            client.subscribe(topics, qos);
            log.info("MQTT subscribed (reconnect={}) to topics under site {}", reconnect, site);
        } catch (Exception ex) {
            log.error("Failed subscribing to MQTT topics", ex);
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("MQTT connection lost: {}", cause != null ? cause.getMessage() : "unknown");
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        if (message.getPayload().length == 0) {
            log.debug("Ignoring empty MQTT payload on topic {}", topic);
            return;
        }

        String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
        try {
            if (topic.endsWith("/scan")) {
                RfidIngestRequest req = objectMapper.readValue(payload, RfidIngestRequest.class);
                var result = iotService.ingestRfid(req);
                log.info("MQTT RFID [{}] -> {}", topic, result.status());
            } else if (topic.endsWith("/telemetry")) {
                GpsIngestRequest req = objectMapper.readValue(payload, GpsIngestRequest.class);
                var result = iotService.ingestGps(req);
                log.info("MQTT GPS [{}] -> {}", topic, result.status());
            } else if (topic.endsWith("/status")) {
                DeviceHeartbeatRequest req = objectMapper.readValue(payload, DeviceHeartbeatRequest.class);
                iotService.handleHeartbeat(req);
                log.info("MQTT STATUS [{}] -> {} {}", topic, req.deviceId(), req.status());
            }
        } catch (Exception ex) {
            log.error("Failed processing MQTT message on topic {}: {}", topic, ex.getMessage());
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // No-op for subscriber
    }

    @PreDestroy
    public void disconnect() {
        retryExecutor.shutdownNow();
        if (client != null && client.isConnected()) {
            try {
                client.disconnect();
                client.close();
            } catch (Exception ex) {
                log.debug("Error closing MQTT client: {}", ex.getMessage());
            }
        }
    }
}
