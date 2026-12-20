package com.tmswms.common.event;

import java.time.Instant;

public record AuditEvent(
        String correlationId,
        Long actorUserId,
        String actorUsername,
        String moduleName,
        String action,
        String entityType,
        String entityId,
        String beforeJson,
        String afterJson,
        String ipAddress,
        Instant occurredAt
) {
    public static AuditEvent of(String moduleName, String action, String entityType, String entityId, String afterJson) {
        return new AuditEvent(null, null, null, moduleName, action, entityType, entityId, null, afterJson, null, Instant.now());
    }
}
