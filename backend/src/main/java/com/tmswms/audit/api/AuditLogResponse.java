package com.tmswms.audit.api;

import com.tmswms.audit.domain.AuditLog;
import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String correlationId,
        Long actorUserId,
        String actorUsername,
        String moduleName,
        String action,
        String entityType,
        String entityId,
        String afterJson,
        Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getCorrelationId(),
                log.getActorUserId(),
                log.getActorUsername(),
                log.getModuleName(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getAfterJson(),
                log.getCreatedAt()
        );
    }
}
