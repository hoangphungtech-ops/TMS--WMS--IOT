package com.tmswms.audit.application;

import com.tmswms.audit.api.AuditLogResponse;
import com.tmswms.audit.domain.AuditLog;
import com.tmswms.audit.infrastructure.AuditLogRepository;
import com.tmswms.common.api.PageResponse;
import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.util.SecurityUtils;
import org.slf4j.MDC;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @EventListener
    @Transactional
    public void onAuditEvent(AuditEvent event) {
        AuditLog entry = new AuditLog();
        entry.setCorrelationId(event.correlationId() != null ? event.correlationId() : MDC.get("correlationId"));
        entry.setActorUserId(event.actorUserId());
        entry.setActorUsername(event.actorUsername() != null ? event.actorUsername() : SecurityUtils.currentUsernameOrSystem());
        entry.setModuleName(event.moduleName());
        entry.setAction(event.action());
        entry.setEntityType(event.entityType());
        entry.setEntityId(event.entityId());
        entry.setBeforeJson(event.beforeJson());
        entry.setAfterJson(event.afterJson());
        entry.setIpAddress(event.ipAddress());
        entry.setCreatedAt(event.occurredAt() != null ? event.occurredAt() : Instant.now());
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> list(String moduleName, Pageable pageable) {
        var page = (moduleName != null && !moduleName.isBlank())
                ? auditLogRepository.findByModuleName(moduleName, pageable)
                : auditLogRepository.findAll(pageable);
        return PageResponse.from(page.map(AuditLogResponse::from));
    }
}
