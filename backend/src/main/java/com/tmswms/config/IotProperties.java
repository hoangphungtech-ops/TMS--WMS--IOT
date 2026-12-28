package com.tmswms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.iot")
public record IotProperties(
        double overspeedKmh,
        long heartbeatTimeoutSeconds,
        double tempMinC,
        double tempMaxC,
        long tempAlertCooldownSeconds
) {
    public IotProperties {
        if (tempAlertCooldownSeconds <= 0) {
            tempAlertCooldownSeconds = 300L;
        }
    }
}
