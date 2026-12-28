package com.tmswms.iot.infrastructure;

import tools.jackson.databind.ObjectMapper;
import com.tmswms.config.MqttProperties;
import com.tmswms.iot.api.IotDtos.DeviceHeartbeatRequest;
import com.tmswms.iot.api.IotDtos.GpsIngestRequest;
import com.tmswms.iot.api.IotDtos.RfidIngestRequest;
import com.tmswms.iot.api.IotDtos.TemperatureIngestRequest;
import com.tmswms.iot.application.IotService;
import jakarta.annotation.PreDestroy;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
public class MqttIngestionAdapter implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttIngestionAdapter.class);

    private final MqttProperties properties;
    private final IotService iotService;
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private volatile MqttClient client;
    private volatile boolean shuttingDown = false;
    private final ScheduledExecutorService retryExecutor =
            Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().factory());

    public MqttIngestionAdapter(
            MqttProperties properties,
            IotService iotService,
            ObjectMapper objectMapper,
            Validator validator
    ) {
        this.properties = properties;
        this.iotService = iotService;
        this.objectMapper = objectMapper;
        this.validator = validator;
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
        if (shuttingDown || client == null || client.isConnected()) {
            return;
        }
        long delayMs = properties.reconnectDelayMs() > 0 ? properties.reconnectDelayMs() : 5000L;
        try {
            client.connect(options);
            log.info("Connected to MQTT broker at {}", properties.brokerUrl());
        } catch (Exception ex) {
            log.warn("MQTT connection failed, retrying in {}ms: {}", delayMs, ex.getMessage());
            if (!shuttingDown && !retryExecutor.isShutdown()) {
                retryExecutor.schedule(() -> tryConnect(options), delayMs, TimeUnit.MILLISECONDS);
            }
        }
    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {
        try {
            String site = properties.siteCode();
            String[] topics = new String[]{
                    "tmswms/v1/" + site + "/rfid/+/scan",
                    "tmswms/v1/" + site + "/gps/+/telemetry",
                    "tmswms/v1/" + site + "/temperature/+/telemetry",
                    "tmswms/v1/" + site + "/devices/+/status"
            };
            int[] qos = new int[]{properties.qos(), properties.qos(), properties.qos(), properties.qos()};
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
        if (message == null || message.getPayload() == null || message.getPayload().length == 0) {
            log.debug("Ignoring empty MQTT payload on topic {}", topic);
            return;
        }

        String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
        try {
            if (topic.contains("/rfid/") && topic.endsWith("/scan")) {
                RfidIngestRequest req = objectMapper.readValue(payload, RfidIngestRequest.class);
                if (!isValid(topic, req)) return;
                var result = iotService.ingestRfid(req);
                log.info("MQTT RFID [{}] -> {}", topic, result.status());
            } else if (topic.contains("/gps/") && topic.endsWith("/telemetry")) {
                GpsIngestRequest req = objectMapper.readValue(payload, GpsIngestRequest.class);
                if (!isValid(topic, req)) return;
                var result = iotService.ingestGps(req);
                log.info("MQTT GPS [{}] -> {}", topic, result.status());
            } else if (topic.contains("/temperature/") && topic.endsWith("/telemetry")) {
                TemperatureIngestRequest req = objectMapper.readValue(payload, TemperatureIngestRequest.class);
                if (!isValid(topic, req)) return;
                var result = iotService.ingestTemperature(req);
                log.info("MQTT TEMP [{}] -> {}", topic, result.status());
            } else if (topic.contains("/devices/") && topic.endsWith("/status")) {
                DeviceHeartbeatRequest req = objectMapper.readValue(payload, DeviceHeartbeatRequest.class);
                if (!isValid(topic, req)) return;
                iotService.handleHeartbeat(req);
                log.info("MQTT STATUS [{}] -> {} {}", topic, req.deviceId(), req.status());
            } else {
                log.debug("Ignoring unrecognized MQTT topic: {}", topic);
            }
        } catch (Exception ex) {
            log.error("Failed processing MQTT message on topic {}: {}", topic, ex.getMessage());
        }
    }

    private <T> boolean isValid(String topic, T dto) {
        if (dto == null) {
            log.warn("Rejected null MQTT payload on topic {}", topic);
            return false;
        }
        Set<ConstraintViolation<T>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            String msg = violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .collect(Collectors.joining("; "));
            log.warn("Rejected invalid MQTT payload on topic {}: {}", topic, msg);
            return false;
        }
        return true;
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // No-op for subscriber
    }

    @PreDestroy
    public void disconnect() {
        shuttingDown = true;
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
