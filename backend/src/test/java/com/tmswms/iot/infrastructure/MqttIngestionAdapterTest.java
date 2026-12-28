package com.tmswms.iot.infrastructure;

import com.tmswms.config.MqttProperties;
import com.tmswms.iot.application.IotService;
import jakarta.validation.Validator;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class MqttIngestionAdapterTest {

    @Test
    void ignoresEmptyRetainedMessageTombstones() {
        MqttProperties properties = new MqttProperties(
                false, "tcp://localhost:1883", "test-client", "", "", "HCM01", 1, 5000
        );
        IotService iotService = mock(IotService.class);
        ObjectMapper objectMapper = mock(ObjectMapper.class);
        Validator validator = mock(Validator.class);
        MqttIngestionAdapter adapter = new MqttIngestionAdapter(properties, iotService, objectMapper, validator);

        adapter.messageArrived("tmswms/v1/HCM01/devices/audit/status", new MqttMessage());

        verifyNoInteractions(iotService, objectMapper);
    }
}
